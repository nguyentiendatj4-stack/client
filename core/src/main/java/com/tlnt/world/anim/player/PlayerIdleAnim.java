package com.tlnt.world.anim.player;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.player.PlayerEntity;
import com.badlogic.gdx.math.Vector2;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class PlayerIdleAnim extends AnimationBehavior<PlayerEntity> {
   public static final PlayerIdleAnim INSTANCE = new PlayerIdleAnim();

   @Override
   public final void onUpdate(PlayerEntity entity, float delta) {
      PlayerEntity player;
      Vector2 velocity = (player = (PlayerEntity)entity).getVelocity();
      if (player.isDead()) {
         player.setAnimationState(AnimationState.DIE);
      } else if (velocity.y > 0.5F) {
         player.setAnimationState(AnimationState.JUMP);
      } else if (velocity.y < -0.5F) {
         player.setAnimationState(AnimationState.FALL);
      } else {
         if (Math.abs(velocity.x) >= 0.5F) {
            player.setAnimationState(AnimationState.MOVE);
            return;
         }
         boolean riding = player.mountRide != null && player.mountRide.isRiding();
         String want = riding ? "ride_idle" : "idle";
         String cur = player.movementComponent != null ? player.movementComponent.getCurrentAnimationName() : "";
         if (!want.equals(cur) && player.movementComponent != null && player.movementComponent.speed != null) {
            if (player.mountRide != null) {
               player.mountRide.playRiderLocomotion(riding, "ride_idle", "idle", true);
            } else {
               player.movementComponent.playAnimation("idle", true, 1.0F);
            }
         }
      }
   }

   @Override
   public final void onEnter(PlayerEntity entity) {
      PlayerEntity player = (PlayerEntity)entity;
      boolean riding = player.mountRide != null && player.mountRide.isRiding();
      if (player.mountRide != null) {
         player.mountRide.playRiderLocomotion(riding, "ride_idle", "idle", true);
      } else {
         player.movementComponent.playAnimation("idle", true, 1.0F);
      }
   }
}
