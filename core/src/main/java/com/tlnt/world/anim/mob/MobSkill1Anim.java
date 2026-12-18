package com.tlnt.world.anim.mob;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;
import com.tlnt.world.projectile.mobskill.MobSkillProjectile;

public final class MobSkill1Anim extends AnimationBehavior<MobEntity> {
   public static final MobSkill1Anim INSTANCE = new MobSkill1Anim();

   @Override
   public final void onUpdate(MobEntity entity, float delta) {
      MobEntity mob;
      if ((mob = (MobEntity)entity).POOL.getAnimationProgress(0) >= 0.5F && mob.skeleton.rangedAttackTarget != null) {
         com.tlnt.world.effect.ElementalVfxProfile prof = com.tlnt.world.effect.ElementalVfxProfile.of(mob);
         MobSkillProjectile.create(mob.getCenterPosition().x + mob.getWidth() / 2.0F * mob.getDirection().vector.x, mob.getCenterPosition().y)
            .setTarget(mob.skeleton.rangedAttackTarget)
            .configureElement(prof);
         mob.skeleton.rangedAttackTarget = null;
      }
   }

   @Override
   public final void onEnter(MobEntity entity) {
      MobEntity mob = (MobEntity)entity;
      mob.POOL.playAnimationWithFallback("skill1", "attack", "idle", false, 1.0F);
      AudioManager.playSound("mob_attack_1", mob.getCenterPosition());
   }

   @Override
   public final void onAnimationEvent(MobEntity entity, String eventName) {
      MobEntity mob;
      (mob = (MobEntity)entity).setAnimationState(AnimationState.MOB_IDLE);
   }
}
