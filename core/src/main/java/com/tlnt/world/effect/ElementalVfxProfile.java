package com.tlnt.world.effect;

import com.badlogic.gdx.graphics.Color;
import com.tlnt.model.mob.MobTemplate;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.world.entity.player.PlayerEntity;
import java.util.Locale;

/**
 * Resolves each mob and boss (all 69 mob species + Mob Bosses + Spirit/Altar/World Bosses)
 * into a signature 7-element VFX kit (projectile, melee hit/slash, boss directional push wave,
 * and boss ground slam eruption).
 */
public enum ElementalVfxProfile {
   FIRE(
      "skeletons/vfxs/mob_vfx_fire", "project", "explosion", 0.32F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_fire", "burst", 0.24F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_fire", "burst", 0.40F, Color.WHITE,
      "skeletons/vfxs/mini_boss_vfx", "default", 0.34F, Color.WHITE
   ),
   ICE(
      "skeletons/vfxs/mob", "project", "explosion", 0.35F, new Color(0.70F, 0.96F, 1.0F, 1.0F),
      "skeletons/vfxs/ice_spike", "ice_spike_1", 0.22F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_slash", "burst", 0.36F, new Color(0.55F, 0.92F, 1.0F, 1.0F),
      "skeletons/vfxs/ice_spike", "ice_spike_3", 0.34F, Color.WHITE
   ),
   LIGHTNING(
      "skeletons/vfxs/thunderbolt", "fly", "explosion", 0.34F, Color.WHITE,
      "skeletons/vfxs/lightning_strike", "lightning_strike", 0.20F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_slash", "burst", 0.38F, new Color(0.84F, 0.68F, 1.0F, 1.0F),
      "skeletons/vfxs/lightning_strike", "lightning_strike", 0.34F, Color.WHITE
   ),
   WATER(
      "skeletons/vfxs/mob_vfx_water", "project", "explosion", 0.32F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_water", "burst", 0.25F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_water", "burst", 0.42F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_water", "burst", 0.44F, new Color(0.80F, 1.0F, 1.0F, 1.0F)
   ),
   NATURE(
      "skeletons/vfxs/mob", "skill3", "skill4", 0.34F, new Color(0.82F, 1.0F, 0.85F, 1.0F),
      "skeletons/vfxs/mob", "skill3", 0.26F, new Color(0.85F, 1.0F, 0.85F, 1.0F),
      "skeletons/vfxs/mob", "skill4", 0.40F, new Color(0.82F, 1.0F, 0.85F, 1.0F),
      "skeletons/vfxs/root_skill", "tied_1", 0.34F, Color.WHITE
   ),
   DARK(
      "skeletons/vfxs/mob_vfx_dark", "project", "explosion", 0.32F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_dark", "burst", 0.25F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_dark", "burst", 0.42F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_dark", "burst", 0.46F, Color.WHITE
   ),
   EARTH(
      "skeletons/vfxs/mob", "attack", "explosion", 0.34F, new Color(1.0F, 0.88F, 0.65F, 1.0F),
      "skeletons/vfxs/mob_vfx_slash", "burst", 0.26F, Color.WHITE,
      "skeletons/vfxs/mob_vfx_slash", "burst", 0.40F, Color.WHITE,
      "skeletons/vfxs/earth_spike", "earth_spike", 0.34F, Color.WHITE
   );

   public final String projSkeleton;
   public final String projAnim;
   public final String projExplosionAnim;
   public final float projScale;
   public final Color projTint;

   public final String meleeSkeleton;
   public final String meleeAnim;
   public final float meleeScale;
   public final Color meleeTint;

   public final String pushSkeleton;
   public final String pushAnim;
   public final float pushScale;
   public final Color pushTint;

   public final String slamSkeleton;
   public final String slamAnim;
   public final float slamScale;
   public final Color slamTint;

   ElementalVfxProfile(
         String projSkeleton, String projAnim, String projExplosionAnim, float projScale, Color projTint,
         String meleeSkeleton, String meleeAnim, float meleeScale, Color meleeTint,
         String pushSkeleton, String pushAnim, float pushScale, Color pushTint,
         String slamSkeleton, String slamAnim, float slamScale, Color slamTint) {
      this.projSkeleton = projSkeleton;
      this.projAnim = projAnim;
      this.projExplosionAnim = projExplosionAnim;
      this.projScale = projScale;
      this.projTint = projTint;
      this.meleeSkeleton = meleeSkeleton;
      this.meleeAnim = meleeAnim;
      this.meleeScale = meleeScale;
      this.meleeTint = meleeTint;
      this.pushSkeleton = pushSkeleton;
      this.pushAnim = pushAnim;
      this.pushScale = pushScale;
      this.pushTint = pushTint;
      this.slamSkeleton = slamSkeleton;
      this.slamAnim = slamAnim;
      this.slamScale = slamScale;
      this.slamTint = slamTint;
   }

   /** Resolve exact element for any MobEntity (handles shared-rig elemental variants via name first, then skeleton). */
   public static ElementalVfxProfile of(MobEntity mob) {
      if (mob == null || mob.POOL2 == null || mob.POOL2.template == null) {
         return EARTH;
      }
      MobTemplate tpl = mob.POOL2.template;
      String name = tpl.name != null ? tpl.name.toLowerCase(Locale.ROOT) : "";
      if (tpl.variants != null && mob.POOL2.variantIndex >= 0 && mob.POOL2.variantIndex < tpl.variants.length) {
         String disp = tpl.variants[mob.POOL2.variantIndex].displayName;
         if (disp != null && !disp.isEmpty()) {
            name = name + " " + disp.toLowerCase(Locale.ROOT);
         }
      }
      String skel = tpl.skeletonPath != null ? tpl.skeletonPath.toLowerCase(Locale.ROOT) : "";
      int slash = skel.lastIndexOf('/');
      String base = slash >= 0 ? skel.substring(slash + 1) : skel;

      // 1. Name-driven variant overrides (e.g., Leopard -> Báo Lửa vs Báo Tuyết)
      if (name.contains("lửa") || name.contains("hỏa") || name.contains("viêm")) {
         return FIRE;
      }
      if (name.contains("hắc") || name.contains("ma ") || name.contains("dạ xoa") || name.contains("bóng tối") || name.contains("gốc cây ma")) {
         return DARK;
      }
      if (name.contains("sấm") || name.contains("sét") || name.contains("chớp") || name.contains("lôi") || name.contains("thiên tích")) {
         return LIGHTNING;
      }
      if (name.contains("băng") || name.contains("tuyết")) {
         return ICE;
      }
      if (name.contains("biển") || name.contains("thuồng luồng") || name.contains("cá ") || name.contains("hải âu") || name.contains("ốc mượn") || name.contains("nước")) {
         return WATER;
      }

      // 2. Skeleton-based mapping across all 69 mob rigs
      if (base.equals("hawk") || base.equals("flame_sprout") || base.equals("rooster") || base.equals("jungle_leopard")) {
         return FIRE;
      }
      if (base.equals("artic_guard") || base.equals("wolf") || base.equals("leopard") || base.equals("mammoth")
            || base.equals("owl") || base.equals("yak")) {
         return ICE;
      }
      if (base.equals("thunder_guard") || base.equals("golem_thunder") || base.equals("golem_lightning")
            || base.startsWith("sky_guard")) {
         return LIGHTNING;
      }
      if (base.equals("ocean_guard") || base.equals("crocodile") || base.startsWith("fish_man")
            || base.equals("mudskipper") || base.equals("hermitcrab") || base.equals("marsh_crab") || base.equals("seagull")) {
         return WATER;
      }
      if (base.equals("forest_elite_lv3") || base.equals("ghost_root") || base.equals("bat")
            || base.equals("moon_wolf") || base.equals("hyena")) {
         return DARK;
      }
      if (base.equals("forest_guard") || base.equals("swamp_guard") || base.startsWith("forest_elite")
            || base.startsWith("carnivorous_flower") || base.equals("ancient_sprout") || base.equals("frog")
            || base.equals("garden_lizard") || base.startsWith("wildboar") || base.equals("zarvok")
            || base.equals("wasp") || base.equals("hive") || base.equals("coconut") || base.equals("deer")) {
         return NATURE;
      }
      return EARTH;
   }

   /** Resolve exact element for Humanoid Spirit / Altar / World Bosses (PlayerEntity with boss skills). */
   public static ElementalVfxProfile ofBoss(PlayerEntity boss) {
      if (boss == null || boss.POOL2 == null) {
         return EARTH;
      }
      String name = boss.POOL2.characterName != null ? boss.POOL2.characterName.toLowerCase(Locale.ROOT) : "";
      String skel = boss.POOL2.skeletonKey != null ? boss.POOL2.skeletonKey.toLowerCase(Locale.ROOT) : "";

      if (name.contains("dạ xoa") || name.contains("ma ảnh") || name.contains("hắc") || name.contains("nguyệt")
            || skel.endsWith("/22") || skel.endsWith("/23") || skel.endsWith("/24")) {
         return DARK;
      }
      if (name.contains("lửa") || name.contains("hỏa") || skel.endsWith("/15")) {
         return FIRE;
      }
      if (name.contains("băng") || name.contains("tuyết") || skel.endsWith("/7")) {
         return ICE;
      }
      if (name.contains("sấm") || name.contains("sét") || name.contains("lôi") || name.contains("thiên")
            || skel.endsWith("/9") || skel.endsWith("/16")) {
         return LIGHTNING;
      }
      if (name.contains("biển") || name.contains("thủy") || skel.endsWith("/8")) {
         return WATER;
      }
      if (name.contains("mộc") || name.contains("rừng") || name.contains("sen") || name.contains("trúc")
            || skel.endsWith("/4") || skel.endsWith("/5") || skel.endsWith("/17")) {
         return NATURE;
      }
      return EARTH;
   }
}
