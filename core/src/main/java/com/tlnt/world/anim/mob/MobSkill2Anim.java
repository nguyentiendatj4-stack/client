package com.tlnt.world.anim.mob;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.engine.scene.GameObject;
import com.tlnt.world.effect.floating.PooledFloatingEffect;
import com.tlnt.world.entity.player.PlayerEntity;

public final class MobSkill2Anim extends AnimationBehavior<MobEntity> {
   public static final MobSkill2Anim INSTANCE = new MobSkill2Anim();

   @Override
   public final void onUpdate(MobEntity entity, float delta) {
      MobEntity mob;
      if ((mob = (MobEntity)entity).skeleton.meleeAttackTarget != null && mob.POOL.getAnimationProgress(0) >= 0.3F) {
         com.tlnt.world.effect.ElementalVfxProfile prof = com.tlnt.world.effect.ElementalVfxProfile.of(mob);
         GameObject targetObj = mob.skeleton.meleeAttackTarget;
         com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
            prof.meleeSkeleton,
            prof.meleeAnim,
            targetObj.getCenterPosition().x,
            targetObj.getCenterPosition().y,
            mob.getDirection(),
            prof.meleeScale,
            prof.meleeTint
         );
         if (targetObj.getEntityType() == EntityType.PLAYER) {
            PlayerEntity targetPlayer = mob.skeleton.meleeAttackTarget;
            PooledFloatingEffect playerEffect;
            (playerEffect = PooledFloatingEffect.POOL.obtain().withDirection(mob.getDirection()))
               .tryPlayAnimation("hit9", false, 1.0F);
            targetPlayer.floatingEffectManager.addEffect(playerEffect);
         } else if (targetObj.getEntityType() == EntityType.MOB) {
            MobEntity targetMob = (MobEntity)(Object)mob.skeleton.meleeAttackTarget;
            PooledFloatingEffect mobEffect;
            PooledFloatingEffect effectRef = mobEffect = PooledFloatingEffect.POOL.obtain().withDirection(mob.getDirection());
            effectRef.tryPlayAnimation("hit9", false, 1.0F);
            targetMob.floatingEffectManager.addEffect(mobEffect);
         }

         mob.skeleton.meleeAttackTarget = null;
      }
   }

   @Override
   public final void onEnter(MobEntity entity) {
      MobEntity mob = (MobEntity)entity;
      mob.POOL.playAnimationWithFallback("skill2", "attack", "skill1", false, 1.0F);
      AudioManager.playSound("mob_attack_2", mob.getCenterPosition());
   }

   @Override
   public final void onAnimationEvent(MobEntity entity, String eventName) {
      MobEntity mob;
      (mob = (MobEntity)entity).setAnimationState(AnimationState.MOB_IDLE);
   }
}
