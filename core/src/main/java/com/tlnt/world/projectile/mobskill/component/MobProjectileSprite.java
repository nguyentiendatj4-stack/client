package com.tlnt.world.projectile.mobskill.component;

import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.world.projectile.mobskill.MobSkillProjectile;
import com.tlnt.world.skeleton.SpineSkeletonComponent;

public final class MobProjectileSprite extends SpineSkeletonComponent {
   public MobSkillProjectile projectile2;
   private String activeSkeletonPath = "skeletons/vfxs/mob";

   public MobProjectileSprite(MobSkillProjectile projectile) {
      super(projectile.getEntity());
      this.projectile2 = projectile;
      this.setRenderOrder(6500000.0F);
      String skeletonPath = "skeletons/vfxs/mob";
      SkeletonLoader.AnimationMixConfig mixConfig = new SkeletonLoader.AnimationMixConfig(0.0F);
      this.requestLayerChange(skeletonPath, 0.35F, mixConfig);
      this.addAnimationListener(new ProjectileExplosionListener(this));
   }

   public void applyElement(com.tlnt.world.effect.ElementalVfxProfile profile) {
      if (profile == null) {
         return;
      }
      this.setTintColor(profile.projTint);
      if (!profile.projSkeleton.equals(this.activeSkeletonPath)) {
         this.activeSkeletonPath = profile.projSkeleton;
         this.clearPendingRequests();
         this.requestLayerChange(profile.projSkeleton, profile.projScale, new SkeletonLoader.AnimationMixConfig(0.0F));
      }
      this.playAnimation(profile.projAnim, true, 1.35F);
   }

}
