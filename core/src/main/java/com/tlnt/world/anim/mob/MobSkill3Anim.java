package com.tlnt.world.anim.mob;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.core.GameMain;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class MobSkill3Anim extends AnimationBehavior<MobEntity> {
   public static final MobSkill3Anim INSTANCE = new MobSkill3Anim();

   @Override
   public final void onUpdate(MobEntity entity, float delta) {
      MobEntity mob;
      if ((mob = (MobEntity)entity).skeleton.attacking) {
         if (mob.POOL.getAnimationProgress(0) >= 0.45F) {
            GameMain.instance.getLoginScreen().box2dDebugRenderer.startShake(1.5F, 0.05F);
            com.tlnt.world.effect.ElementalVfxProfile prof = com.tlnt.world.effect.ElementalVfxProfile.of(mob);
            float dirX = mob.getDirection().vector.x;
            if (dirX == 0.0F) {
               dirX = 1.0F;
            }
            float cx = mob.getCenterPosition().x;
            float cy = mob.getCenterPosition().y;
            com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
               prof.pushSkeleton, prof.pushAnim, cx + dirX * 1.4F, cy, mob.getDirection(), prof.pushScale, prof.pushTint
            );
            com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
               prof.pushSkeleton, prof.pushAnim, cx + dirX * 3.1F, cy, mob.getDirection(), prof.pushScale * 0.90F, prof.pushTint
            );
            mob.skeleton.attacking = false;
         }
      }
   }

   @Override
   public final void onEnter(MobEntity entity) {
      MobEntity mob = (MobEntity)entity;
      mob.POOL.playAnimationWithFallback("skill3", "skill1", "attack", false, 1.0F);
      mob.skeleton.attacking = true;
      AudioManager.playSound("mob_skill_3", mob.getCenterPosition());
      float dirX = mob.getDirection().vector.x;
      if (dirX == 0.0F) {
         dirX = 1.0F;
      }
      com.tlnt.world.effect.BossTelegraphComponent.spawnLane(
         mob.getPosition().x, mob.getPosition().y, dirX, 6.2F, 1.8F, 0.68F, "ĐẨY VĂNG!"
      );
   }

   @Override
   public final void onAnimationEvent(MobEntity entity, String eventName) {
      MobEntity mob;
      (mob = (MobEntity)entity).setAnimationState(AnimationState.MOB_IDLE);
   }
}
