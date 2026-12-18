package com.tlnt.world.entity;

import com.tlnt.core.GameState;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.engine.pool.ObjectPool;
import com.tlnt.engine.scene.GameObject;
import com.tlnt.screen.BaseScreen;
import com.tlnt.world.entity.combattext.FloatingCombatText;
import com.tlnt.world.entity.player.PlayerEntity;

public abstract class WorldEntity extends GameObject implements ObjectPool.Poolable {

   public WorldEntity(BaseScreen screen, int id, EntityType entityType) {
      super(id, screen, entityType);
   }

   public void onHit(WorldEntity attacker, long currentHp, long damage, boolean isHeal) {
      if (attacker != null && shouldFaceVictim(attacker)) {
         attacker.faceTowards(this.getPosition());
      }

      PlayerEntity local = PlayerEntity.getInstance();
      boolean involvesLocal = this.equals(local) || (attacker != null && attacker.equals(local));
      if (damage != 0L) {
         if (attacker != null && attacker.equals(local) && !this.equals(local)) {
            com.tlnt.ui.hud.widget.ComboCounterWidget.registerHit(isHeal);
         }
         // In Crowd FX Reduction mode, skip non-crit floating numbers from unrelated remote players
         if (!involvesLocal && !isHeal && com.tlnt.core.Settings.shouldThrottleOtherPlayerFx()) {
            return;
         }
         String dmgLabel = isHeal ? ("CHÍ MẠNG -" + damage + "!") : ("-" + damage);
         FloatingCombatText.POOL2
            .obtain()
            .init(dmgLabel, isHeal ? FloatingCombatText.CombatTextType.HEAL : FloatingCombatText.CombatTextType.CRITICAL, this.getCenterPosition());
      } else {
         if (!involvesLocal && com.tlnt.core.Settings.shouldThrottleOtherPlayerFx()) {
            return;
         }
         FloatingCombatText combatText = FloatingCombatText.POOL2.obtain();
         String text;
         if (this.equals(local)) {
            text = "né";
         } else {
            text = "hụt";
         }

         combatText.init(text, FloatingCombatText.CombatTextType.BONUS, this.getCenterPosition());
      }
   }

   /**
    * When the local player hits several targets (area skills) it only turns towards the SELECTED TARGET — it used to turn
    * towards each target hit, with mobs on both sides -> flipping left / right every hit, and the camera look-ahead jerked.
    * Targets at almost the same x do not flip it either (the sign of dx is just noise).
    */
   private boolean shouldFaceVictim(WorldEntity attacker) {
      if (attacker != PlayerEntity.getInstance()) {
         return true;
      }
      if (GameState.targetEntity != null && GameState.targetEntity != this && !GameState.targetEntity.isDead()) {
         return false;
      }
      return Math.abs(this.getPosition().x - attacker.getPosition().x) > 0.1F;
   }

   public boolean isDead() {
      return false;
   }

   public boolean isAlive() {
      return true;
   }

   public float getHpPercent() {
      return 0.0F;
   }

   @Override
   public void reset() {
   }

}
