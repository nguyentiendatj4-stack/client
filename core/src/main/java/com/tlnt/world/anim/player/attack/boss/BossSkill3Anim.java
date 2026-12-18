package com.tlnt.world.anim.player.attack.boss;

import com.tlnt.world.anim.AnimationBehavior;
import com.tlnt.world.entity.player.PlayerEntity;
import com.tlnt.core.GameMain;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.AnimationState;
import com.tlnt.engine.scene.GameObject;

public final class BossSkill3Anim extends AnimationBehavior<PlayerEntity> {
   public static final BossSkill3Anim INSTANCE = new BossSkill3Anim();

   @Override
   public final void onExit(PlayerEntity entity) {
      PlayerEntity player;
      (player = (PlayerEntity)entity).target2.setEnabled(false);
   }

   @Override
   public final void onUpdate(PlayerEntity entity, float delta) {
      PlayerEntity player;
      if ((player = (PlayerEntity)entity).skeleton.skill28Flag) {
         if (player.movementComponent.getAnimationProgress(0) >= 0.4F) {
            GameMain.instance.getLoginScreen().box2dDebugRenderer.startShake(0.5F, 0.05F);
            com.tlnt.world.effect.ElementalVfxProfile prof = com.tlnt.world.effect.ElementalVfxProfile.ofBoss(player);
            float bx = player.getPosition().x;
            float by = player.getPosition().y + 0.35F;
            com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
               prof.slamSkeleton, prof.slamAnim, bx, by, player.getDirection(), prof.slamScale, prof.slamTint
            );
            com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
               prof.slamSkeleton, prof.slamAnim, bx - 2.1F, by, player.getDirection(), prof.slamScale * 0.85F, prof.slamTint
            );
            com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
               prof.slamSkeleton, prof.slamAnim, bx + 2.1F, by, player.getDirection(), prof.slamScale * 0.85F, prof.slamTint
            );
            player.skeleton.skill28Flag = false;
         }
      }

      if (player.movementComponent.getAnimationProgress(0) >= 1.0F) {
         player.setAnimationState(AnimationState.IDLE);
      }
   }

   @Override
   public final void onEnter(PlayerEntity entity) {
      String animName = "stick/skill3";
      PlayerEntity player = (PlayerEntity)entity;
      player.movementComponent.playAnimation(animName, false, 1.0F);
      AudioManager.playSound("boss_skill_3", player.getCenterPosition());
      com.tlnt.world.effect.BossTelegraphComponent.spawnRadial(
         player.getPosition().x, player.getPosition().y + 0.08F, 4.4F, 0.72F, "ĐỊA CHẤN!"
      );
   }

   @Override
   public final void onAnimationEvent(PlayerEntity entity, String eventName) {
      PlayerEntity player;
      (player = (PlayerEntity)entity).setAnimationState(AnimationState.IDLE);
   }
}
