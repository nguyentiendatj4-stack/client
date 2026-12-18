package com.tlnt.world.anim.player.attack.boss;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.player.PlayerEntity;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class BossSkill2Anim extends AnimationBehavior<PlayerEntity> {
   public static final BossSkill2Anim INSTANCE = new BossSkill2Anim();

   @Override
   public final void onExit(PlayerEntity entity) {
      PlayerEntity player;
      (player = (PlayerEntity)entity).target2.setEnabled(false);
   }

   @Override
   public final void onUpdate(PlayerEntity entity, float delta) {
      PlayerEntity player;
      if ((player = (PlayerEntity)entity).movementComponent.getAnimationProgress(0) >= 1.0F) {
         player.setAnimationState(AnimationState.IDLE);
      }
   }

   @Override
   public final void onEnter(PlayerEntity entity) {
      String animName = "stick/skill2";
      PlayerEntity player = (PlayerEntity)entity;
      player.movementComponent.playAnimation(animName, false, 1.0F);
      AudioManager.playSound("boss_skill_2", player.getCenterPosition());
      com.tlnt.world.effect.ElementalVfxProfile prof = com.tlnt.world.effect.ElementalVfxProfile.ofBoss(player);
      float dirX = player.getDirection().vector.x == 0.0F ? 1.0F : player.getDirection().vector.x;
      float cx = player.getCenterPosition().x;
      float cy = player.getCenterPosition().y;
      com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
         prof.pushSkeleton, prof.pushAnim, cx + dirX * 1.4F, cy, player.getDirection(), prof.pushScale, prof.pushTint
      );
      com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
         prof.pushSkeleton, prof.pushAnim, cx + dirX * 2.9F, cy, player.getDirection(), prof.pushScale * 0.90F, prof.pushTint
      );
   }

   @Override
   public final void onAnimationEvent(PlayerEntity entity, String eventName) {
      PlayerEntity player;
      (player = (PlayerEntity)entity).setAnimationState(AnimationState.IDLE);
   }
}
