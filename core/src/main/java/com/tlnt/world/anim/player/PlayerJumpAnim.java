package com.tlnt.world.anim.player;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.player.PlayerEntity;
import com.badlogic.gdx.math.Vector2;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class PlayerJumpAnim extends AnimationBehavior<PlayerEntity> {
   public static final PlayerJumpAnim INSTANCE = new PlayerJumpAnim();

   @Override
   public final void onUpdate(PlayerEntity entity, float delta) {
      PlayerEntity player;
      Vector2 velocity;
      if ((velocity = (player = (PlayerEntity)entity).getVelocity()).y < -0.5F) {
         player.setAnimationState(AnimationState.FALL);
      } else {
         if (velocity.y == 0.0F) {
            if (Math.abs(velocity.x) >= 0.5F) {
               player.setAnimationState(AnimationState.MOVE);
               return;
            }

            player.setAnimationState(AnimationState.IDLE);
         }
      }
   }

   @Override
   public final void onEnter(PlayerEntity entity) {
      PlayerEntity player = (PlayerEntity)entity;
      boolean riding = player.mountRide != null && player.mountRide.isRiding();
      if (player.mountRide != null) {
         player.mountRide.playRiderLocomotion(riding, "ride_jump", "jump", false);
      } else {
         player.movementComponent.playAnimation("jump", false, 1.0F);
      }
      player.movementComponent.triggerSquashStretch(riding ? 0.94F : 0.90F, riding ? 1.07F : 1.13F, 0.14F);
      AudioManager.playSound("jump", player.getCenterPosition());
   }
}
