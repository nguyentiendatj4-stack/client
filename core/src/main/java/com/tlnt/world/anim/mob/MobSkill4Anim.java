package com.tlnt.world.anim.mob;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.core.GameMain;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class MobSkill4Anim extends AnimationBehavior<MobEntity> {
   public static final MobSkill4Anim INSTANCE = new MobSkill4Anim();

   @Override
   public final void onUpdate(MobEntity entity, float delta) {
      MobEntity mob;
      if ((mob = (MobEntity)entity).skeleton.attacking && mob.POOL.getAnimationProgress(0) >= 0.45F) {
         GameMain.instance.getLoginScreen().box2dDebugRenderer.startShake(0.5F, 0.05F);
         com.tlnt.world.effect.ElementalVfxProfile prof = com.tlnt.world.effect.ElementalVfxProfile.of(mob);
         float bx = mob.getPosition().x;
         float by = mob.getPosition().y + 0.35F;
         com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
            prof.slamSkeleton, prof.slamAnim, bx, by, mob.getDirection(), prof.slamScale, prof.slamTint
         );
         com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
            prof.slamSkeleton, prof.slamAnim, bx - 2.2F, by, mob.getDirection(), prof.slamScale * 0.84F, prof.slamTint
         );
         com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
            prof.slamSkeleton, prof.slamAnim, bx + 2.2F, by, mob.getDirection(), prof.slamScale * 0.84F, prof.slamTint
         );
         mob.skeleton.attacking = false;
      }
   }

   @Override
   public final void onEnter(MobEntity entity) {
      MobEntity mob = (MobEntity)entity;
      mob.POOL.playAnimationWithFallback("skill4", "skill1", "attack", false, 1.0F);
      mob.skeleton.attacking = true;
      AudioManager.playSound("mob_skill_4", mob.getCenterPosition());
      com.tlnt.world.effect.BossTelegraphComponent.spawnRadial(
         mob.getPosition().x, mob.getPosition().y + 0.08F, 4.6F, 0.78F, "CHẤN ĐỘNG!"
      );
   }

   @Override
   public final void onAnimationEvent(MobEntity entity, String eventName) {
      MobEntity mob;
      (mob = (MobEntity)entity).setAnimationState(AnimationState.MOB_IDLE);
   }
}
