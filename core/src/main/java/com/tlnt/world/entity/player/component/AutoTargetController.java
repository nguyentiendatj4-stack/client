package com.tlnt.world.entity.player.component;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.model.mob.MobTemplate;
import com.tlnt.model.player.FactionStatus;
import com.tlnt.model.skill.LearnedSkill;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.util.GameUtils;
import com.tlnt.world.entity.WorldEntity;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.world.entity.player.PlayerEntity;

public final class AutoTargetController extends BaseComponent {
   public PlayerEntity autoFlipEnabled;
   public boolean projectile = false;
   public boolean speed = true;
   public ObjectSet<MobTemplate> active = new ObjectSet<>();
   public Array<LearnedSkill> projectile2 = new Array<>();
   public long lastTemplate;
   private long lastAutoSkillSwitchTime;
   private long lastPkBlockedNoticeTime;
   /** Target that cannot be reached (stuck on terrain) -> time it may be selected again. */
   private final ObjectMap<WorldEntity, Long> unreachableUntil = new ObjectMap<>();
   private static final long UNREACHABLE_MS = 5_000L;

   /** True when the player explicitly enabled "Tự động đánh Boss" (stored inverted in autoIgnorePlayersAndBosses for op 46 wire compatibility). */
   public static boolean isAutoBossEnabled() {
      return !Settings.autoIgnorePlayersAndBosses;
   }

   /** Humanoid Boss spawned as PlayerEntity (AltarBoss / Spirit World Boss / Linh Thần / Cổ Thần). Excludes real players and companion pets/escorts. */
   public static boolean isHumanoidBoss(PlayerEntity other) {
      return other != null
         && other.POOL2 != null
         && other.isMountClass()
         && other.POOL2.showHealthBar
         && other.getId() < 0
         && other.getId() > Integer.MIN_VALUE / 4;
   }

   /** Mob-type World Boss / Dungeon Boss template (base variant idx 0 has showHealthBar == true: Sơn Mộc Hộ Pháp, Vệ Thần..., Hắc Thần Linh Mộc). */
   public static boolean isBossMobTemplate(MobTemplate template) {
      return template != null
         && template.variants != null
         && template.variants.length > 0
         && template.variants[0] != null
         && template.variants[0].showHealthBar;
   }

   public static boolean isBossMob(MobEntity mob) {
      return mob != null && mob.POOL2 != null && isBossMobTemplate(mob.POOL2.template);
   }

   private boolean withinAutoRange(WorldEntity entity) {
      return Settings.autoAttackRange == 0
         || entity.getPosition().dst(Settings.autoAttackAnchor) <= Settings.autoAttackRange / 100.0F;
   }

   /**
    * Strict auto-combat target filter:
    * - NEVER auto-targets real players (PvP requires turning on PK flag and manual attack).
    * - Bosses (both Humanoid Bosses and Mob Bosses) are ONLY targeted when "Tự động đánh Boss" is ON.
    * - Normal mobs are ONLY targeted if "Tất cả" is checked OR their MobTemplate is explicitly selected,
    *   respecting "Né siêu quái" and "Phạm vi đánh".
    */
   public final boolean isValidAutoTarget(WorldEntity target) {
      if (target == null || target.isDead() || this.isUnreachable(target)) {
         return false;
      }
      if (target.getEntityType() == EntityType.PLAYER) {
         PlayerEntity other = (PlayerEntity)target;
         return isAutoBossEnabled()
            && isHumanoidBoss(other)
            && !other.isLocalPlayer()
            && this.withinAutoRange(other);
      }
      if (target.getEntityType() == EntityType.MOB) {
         MobEntity mob = (MobEntity)target;
         if (mob.POOL2 == null || mob.POOL2.template == null || !this.withinAutoRange(mob)) {
            return false;
         }
         if (isBossMob(mob)) {
            return isAutoBossEnabled();
         }
         return (this.speed || this.active.contains(mob.POOL2.template))
            && (!Settings.autoAvoidEliteMobs || mob.POOL2.variantIndex == 0);
      }
      return false;
   }

   /**
    * Target standing somewhere unreachable (e.g. a mob below solid ground with the player above): skipped for {@link #UNREACHABLE_MS}. Auto
    * used to reselect that same mob (or alternate between 2 mobs on either side) -> standing in place turning left / right forever.
    */
   public final void markUnreachable(WorldEntity target) {
      if (target != null && this.projectile) {
         this.unreachableUntil.put(target, System.currentTimeMillis() + UNREACHABLE_MS);
      }
   }

   private boolean isUnreachable(WorldEntity target) {
      Long until = this.unreachableUntil.get(target);
      if (until == null) {
         return false;
      }
      if (System.currentTimeMillis() >= until) {
         this.unreachableUntil.remove(target);
         return false;
      }
      return true;
   }

   public AutoTargetController(PlayerEntity player) {
      super(player.getEntity());
      this.autoFlipEnabled = player;
   }

   @Override
   public final void update(float delta) {
      if (this.autoFlipEnabled.isLocalPlayer()) {
         if (GameUtils.hasElapsed(this.lastTemplate, 100)) {
            this.lastTemplate = System.currentTimeMillis();
            AutoTargetController controller = this;
            if (this.projectile) {
               WorldEntity target = GameState.targetEntity;
               if (target != null && !this.isValidAutoTarget(target)) {
                  GameState.setTargetEntity(null);
                  target = null;
               }

               if (target == null) {
                  float nearestDist = Float.MAX_VALUE;
                  WorldEntity nearest = null;

                  // 1) Humanoid Bosses (only when "Tự động đánh Boss" is explicitly enabled; NEVER real players).
                  if (isAutoBossEnabled()) {
                     for (PlayerEntity otherPlayer : GameState.nearbyPlayers) {
                        float bossDist;
                        if (controller.isValidAutoTarget(otherPlayer)
                           && (bossDist = otherPlayer.distanceTo(PlayerEntity.getInstance())) < nearestDist) {
                           nearestDist = bossDist;
                           nearest = otherPlayer;
                        }
                     }
                  }

                  // 2) Eligible Mobs (selected normal mobs, plus Mob Bosses ONLY when "Tự động đánh Boss" is enabled).
                  Array.ArrayIterator mobIterator = GameState.nearbyMobs.iterator();
                  while (mobIterator.hasNext()) {
                     MobEntity mob = (MobEntity)mobIterator.next();
                     float mobDist;
                     if (controller.isValidAutoTarget(mob)
                        && (mobDist = mob.distanceTo(PlayerEntity.getInstance())) < nearestDist) {
                        nearestDist = mobDist;
                        nearest = mob;
                     }
                  }

                  if (nearest != null) {
                     GameState.setTargetEntity(nearest);
                     target = nearest;
                  }
               }

               if (controller.autoFlipEnabled.getAnimationState().allowsInteraction) {
                  controller.selectBestAutoSkill(target);
                  LearnedSkill activeSkill = GameState.selectedSkill;
                  if (controller.autoFlipEnabled.interactionController != null
                     && activeSkill != null
                     && activeSkill.skill != null
                     && controller.shouldAutoInteract(activeSkill, target)) {
                     controller.autoFlipEnabled.interactionController.interact(false);
                  }
               }
            }
         }
      }
   }

   /**
    * Smart auto-skill priority rotation:
    * 1) Emergency heal/shield (4 Trụ Đá Hộ Thân when HP < 70%).
    * 2) Fast combat self-buffs (10 Kết Giới Linh Tiễn, 16 Tật Phong Bộ) & clone (28 Ảo Ảnh Tiên when close).
    * 3) Ready active offensive skills & in-reach AoE spins (5, 42) — preferring in-reach skills and higher cooldown/power first.
    * 4) Basic attack fallback (1, 2, 8, 14, 20, 26) while active skills are on cooldown or out of MP.
    * Strictly respects the 6 checkboxes in Settings.autoSkillSlotEnabled[0..5].
    */
   private void selectBestAutoSkill(WorldEntity activeTarget) {
      com.tlnt.ui.hud.widget.SkillBar skillBar = GameMain.instance != null
         && GameMain.instance.getLoginScreen() != null
         && GameMain.instance.getLoginScreen().debugScrollPane != null
         && GameMain.instance.getLoginScreen().debugScrollPane.POOL2 != null
         ? GameMain.instance.getLoginScreen().debugScrollPane.POOL2.skillBar
         : null;
      if (skillBar == null || skillBar.skillButtons == null) {
         return;
      }

      boolean anySlotEnabled = false;
      LearnedSkill bestSkill = null;
      int bestScore = -1;
      int count = Math.min(skillBar.skillButtons.length, Settings.autoSkillSlotEnabled.length);

      for (int i = 0; i < count; i++) {
         if (!Settings.autoSkillSlotEnabled[i]) {
            continue;
         }
         anySlotEnabled = true;
         LearnedSkill slotSkill = skillBar.skillButtons[i].getSkill();
         int score = this.scoreAutoSkill(slotSkill, i, activeTarget);
         if (score > bestScore) {
            bestScore = score;
            bestSkill = slotSkill;
         }
      }

      if (!anySlotEnabled || bestSkill == null || bestSkill == GameState.selectedSkill) {
         return;
      }

      if (GameUtils.hasElapsed(this.lastAutoSkillSwitchTime, 150)) {
         this.lastAutoSkillSwitchTime = System.currentTimeMillis();
         GameState.selectedSkill = bestSkill;
         skillBar.refresh();
         ServerPacketSender.getInstance().sendSkillUse(bestSkill.skill.id);
      }
   }

   private boolean shouldAutoInteract(LearnedSkill skill, WorldEntity target) {
      if (skill.skill.targetType == 2) {
         return this.isSelfCastSkillUsableNow(skill, target);
      }
      return target != null && !target.isDead();
   }

   private int scoreAutoSkill(LearnedSkill skill, int slotIndex, WorldEntity target) {
      if (!this.canUseSkill(skill, false)) {
         return -1;
      }

      int id = skill.skill.id;
      int cdScore = Math.max(0, skill.levelData.cooldownMillis) / 10;

      if (skill.skill.targetType == 2) {
         if (!this.isSelfCastSkillUsableNow(skill, target)) {
            return -1;
         }
         if (id == 4) {
            return 600_000 + slotIndex;
         }
         if (skill.levelData.rangeX > 0 || skill.levelData.rangeY > 0) {
            return 240_000 + cdScore + slotIndex;
         }
         if (id == 28) {
            return 380_000 + cdScore + slotIndex;
         }
         return 400_000 + cdScore + slotIndex;
      }

      if (target == null || target.isDead()) {
         return -1;
      }

      boolean inReach = AttackReach.inReach(this.autoFlipEnabled, target, skill.levelData);
      if (isBasicAttackSkill(skill)) {
         return 10_000 + (inReach ? 5_000 : 0) + slotIndex;
      }

      int score = (inReach ? 240_000 : 200_000) + cdScore + slotIndex;
      if (id == 22 && this.isPlayerHpBelowPercent(75)) {
         score += 20_000;
      }
      return score;
   }

   private boolean isSelfCastSkillUsableNow(LearnedSkill skill, WorldEntity target) {
      if (skill == null || skill.skill == null || skill.levelData == null) {
         return false;
      }
      int id = skill.skill.id;
      if (id == 4) {
         // 4 Trụ Đá Hộ Thân channels 5s stationary -> only pop when injured (HP < 70% in combat, or < 60% idle).
         return target != null && !target.isDead()
            ? this.isPlayerHpBelowPercent(70)
            : this.isPlayerHpBelowPercent(60);
      }
      if (target == null || target.isDead()) {
         return false;
      }
      if (skill.levelData.rangeX > 0 || skill.levelData.rangeY > 0) {
         // Self-cast AoE spin (5 Cuồng Phong Búa, 42 Loạn Ảnh Bát Phương): only spin when target is inside AoE reach.
         return AttackReach.inReach(this.autoFlipEnabled, target, skill.levelData);
      }
      if (id == 28) {
         // 28 Ảo Ảnh Tiên (dash 300px + whip clone): cast once target is reasonably close.
         float dx = Math.abs(target.getPosition().x - this.autoFlipEnabled.getPosition().x);
         float dy = Math.abs(target.getPosition().y - this.autoFlipEnabled.getPosition().y);
         return dx <= 6.5F && dy <= 2.5F;
      }
      return true;
   }

   private boolean isPlayerHpBelowPercent(int percent) {
      long maxHp = this.autoFlipEnabled.POOL2.maxHp;
      return maxHp > 0L && this.autoFlipEnabled.POOL2.currentHp * 100L < maxHp * (long)percent;
   }

   private static boolean isBasicAttackSkill(LearnedSkill skill) {
      int id = skill.skill.id;
      return id == 1 || id == 2 || id == 8 || id == 14 || id == 20 || id == 26
         || (skill.levelData != null && skill.levelData.cooldownMillis <= 1000);
   }

   public final boolean canTargetPlayer(PlayerEntity other) {
      if (other == null || other.POOL2 == null || other.isLocalPlayer()) {
         return false;
      }
      // Humanoid Bosses (AltarBoss / Spirit World Boss) are always attackable manually regardless of PK flag.
      if (isHumanoidBoss(other)) {
         return true;
      }
      // Companion pets & escort entities (classId == 8 without boss health bar) can never be attacked.
      if (other.isMountClass()) {
         return false;
      }
      // Active Duel (op 41): always allowed between the two duelists.
      if (this.autoFlipEnabled.POOL2.isInParty && this.autoFlipEnabled.POOL2.partyLeaderId == other.getId()) {
         return true;
      }
      FactionStatus.FactionType myFaction = this.autoFlipEnabled.POOL2.factionStatus.faction;
      FactionStatus.FactionType otherFaction = other.POOL2.factionStatus.faction;
      boolean myIsEnemy = this.autoFlipEnabled.POOL2.isEnemy;
      boolean otherIsEnemy = other.POOL2.isEnemy;
      if (myIsEnemy || otherIsEnemy) {
         return false;
      }
      switch (myFaction) {
         case NEUTRAL:
            // Chưa bật cờ PK (Hòa bình) -> KHÔNG đánh được người chơi khác!
            return false;
         case FACTION_A:
            // Cờ Tổ đội: đánh người đã bật cờ khác tổ đội.
            if (otherFaction == FactionStatus.FactionType.NEUTRAL) {
               return false;
            }
            return this.autoFlipEnabled.POOL2.partyId == -1
               || this.autoFlipEnabled.POOL2.partyId != other.POOL2.partyId;
         case FACTION_C:
            // Cờ Bộ lạc: đánh người đã bật cờ khác bộ lạc.
            if (otherFaction == FactionStatus.FactionType.NEUTRAL) {
               return false;
            }
            return this.autoFlipEnabled.POOL2.guildId == -1
               || this.autoFlipEnabled.POOL2.guildId != other.POOL2.guildId;
         case FACTION_B:
            // Cờ Thử thách (Đồ sát): đã bật cờ đỏ, đánh được người chơi khác.
            return true;
         default:
            return false;
      }
   }

   /** Shows a clear, rate-limited floating message when manual PvP is blocked by PK flag rules. */
   public final void notifyPlayerAttackBlocked(PlayerEntity other) {
      if (this.projectile || other == null || other.POOL2 == null || other.isMountClass()) {
         return;
      }
      if (!GameUtils.hasElapsed(this.lastPkBlockedNoticeTime, 1500)) {
         return;
      }
      this.lastPkBlockedNoticeTime = System.currentTimeMillis();
      FactionStatus.FactionType myFaction = this.autoFlipEnabled.POOL2.factionStatus.faction;
      if (myFaction == FactionStatus.FactionType.NEUTRAL) {
         GameMain.postFloatingMessage("Hãy bật cờ PK trước khi tấn công người chơi khác!");
      } else if (other.POOL2.factionStatus.faction == FactionStatus.FactionType.NEUTRAL) {
         GameMain.postFloatingMessage("Mục tiêu đang ở chế độ Hòa bình! Hãy bật cờ Thử thách hoặc đợi mục tiêu bật cờ.");
      } else {
         GameMain.postFloatingMessage("Không thể tấn công mục tiêu này ở trạng thái cờ hiện tại!");
      }
   }

   public final boolean canUseSkill(LearnedSkill skill, boolean showMessage) {
      if (skill == null || skill.skill == null || skill.levelData == null) {
         return false;
      } else if (isWeaponRequirementBlocked(skill)) {
         if (showMessage && !this.projectile) {
            GameMain.postFloatingMessage(getWeaponBlockedMessage(skill));
         }

         return false;
      } else if (PlayerEntity.getInstance().POOL2.activityPointsCurrent == 0) {
         if (showMessage && !this.projectile) {
            GameMain.postFloatingMessage("Thể thực đã cạn, hãy nghỉ ngơi để lấy lại sức!");
         }

         return false;
      } else if (!isSkillReady(skill)) {
         if (showMessage) {
            ;
         }

         return false;
      } else {
         long manaCost = 0L;
         switch (skill.skill.manaCostType) {
            case 1:
               manaCost = (long)skill.levelData.manaCost;
               break;
            case 2:
               manaCost = PlayerEntity.getInstance().POOL2.maxMp * (long)skill.levelData.manaCost / 100L;
         }

         if (PlayerEntity.getInstance().POOL2.currentMp < manaCost) {
            if (showMessage && !this.projectile) {
               GameMain.postFloatingMessage("Không đủ năng lượng để sử dụng chiêu thức này!");
            }

            return false;
         } else {
            return true;
         }
      }
   }

   public static boolean isWeaponRequirementBlocked(LearnedSkill skill) {
      if (skill.skill.id == 1) {
         if (PlayerEntity.getInstance().POOL2.weaponType != -1) {
            return true;
         }
      } else {
         if (PlayerEntity.getInstance().POOL2.weaponType == -1) {
            return true;
         }
      }

      return false;
   }

   public static String getWeaponBlockedMessage(LearnedSkill skill) {
      if (skill.skill.id == 1) {
         if (PlayerEntity.getInstance().POOL2.weaponType != -1) {
            return "Đang mang vũ khí! không thể sử dụng kỹ năng này";
         }
      } else {
         if (PlayerEntity.getInstance().POOL2.weaponType == -1) {
            return "Chưa mang vũ khí! không thể sử dụng kỹ năng này";
         }
      }

      return "";
   }

   public static boolean isSkillReady(LearnedSkill skill) {
      return GameUtils.hasElapsed(skill.lastCastTime, skill.levelData != null ? skill.levelData.cooldownMillis : 0);
   }

}
