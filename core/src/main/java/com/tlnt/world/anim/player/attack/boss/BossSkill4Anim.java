package com.tlnt.world.anim.player.attack.boss;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.player.PlayerEntity;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class BossSkill4Anim extends AnimationBehavior<PlayerEntity> {
   public static final BossSkill4Anim INSTANCE = new BossSkill4Anim();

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
      String animName = "stick/skill4";
      PlayerEntity player = (PlayerEntity)entity;
      player.movementComponent.playAnimation(animName, false, 1.0F);
      AudioManager.playSound("boss_skill_special", player.getCenterPosition());
      float dirX = player.getDirection().vector.x;
      if (dirX == 0.0F) {
         dirX = 1.0F;
      }
      com.tlnt.world.effect.BossTelegraphComponent.spawnLane(
         player.getPosition().x, player.getPosition().y, dirX, 5.8F, 1.8F, 0.75F, "ĐỘT KÍCH!"
      );
   }

   @Override
   public final void onAnimationEvent(PlayerEntity entity, String eventName) {
      PlayerEntity player;
      (player = (PlayerEntity)entity).setAnimationState(AnimationState.IDLE);
   }
}
