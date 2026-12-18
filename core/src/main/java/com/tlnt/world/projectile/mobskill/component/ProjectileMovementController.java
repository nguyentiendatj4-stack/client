package com.tlnt.world.projectile.mobskill.component;

import com.badlogic.gdx.math.Vector2;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.world.entity.mob.MobEntity;
import com.tlnt.world.entity.player.PlayerEntity;
import com.tlnt.world.projectile.mobskill.MobSkillProjectile;

public final class ProjectileMovementController extends BaseComponent {
   public MobSkillProjectile projectile;
   public float speed = 20.0F;
   public boolean active;
   private float lifeTimer;

   public ProjectileMovementController(MobSkillProjectile projectile) {
      super(projectile.getEntity());
      this.projectile = projectile;
   }

   @Override
   public final void onEnable() {
      this.active = true;
      this.lifeTimer = 3.0F;
   }

   @Override
   public final void update(float delta) {
      if (this.active) {
         this.lifeTimer -= delta;
         if (this.lifeTimer <= 0.0F || this.projectile.getTarget() == null || !this.projectile.getTarget().isActive()) {
            this.active = false;
            MobSkillProjectile.release(this.projectile);
            return;
         }
      }
      if (this.projectile.getTarget() != null && this.active) {
         Vector2 dir;
         float dist = (dir = this.projectile.getTarget().getCenterPosition().cpy().sub(this.projectile.getPosition())).len();
         if (dir.x != 0.0F) {
            this.projectile.POOL2.setMixDuration(dir.angleDeg());
         }

         if (dir.nor().scl(this.speed).scl(delta).len() > dist) {
            com.tlnt.world.effect.ElementalVfxProfile prof = this.projectile.elementalProfile;
            if (prof != null) {
               com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
                  prof.meleeSkeleton,
                  prof.meleeAnim,
                  this.projectile.getTarget().getCenterPosition().x,
                  this.projectile.getTarget().getCenterPosition().y,
                  this.projectile.getDirection(),
                  prof.meleeScale,
                  prof.meleeTint
               );
            } else {
               switch (this.projectile.getTarget().getEntityType()) {
                  case PLAYER:
                     ((PlayerEntity)this.projectile.getTarget()).mobSkillEffect.playSkillAnimation();
                     break;
                  case MOB:
                     ((MobEntity)this.projectile.getTarget()).skillEffect.playSkillAnimation();
               }
            }

            String expAnim = prof != null ? prof.projExplosionAnim : "explosion";
            if (!this.projectile.POOL2.getCurrentAnimationName().equals(expAnim)) {
               this.active = false;
               if (!this.projectile.POOL2.playAnimation(expAnim, false, 1.0F)) {
                  MobSkillProjectile.release(this.projectile);
                  return;
               }
               AudioManager.playSound("hit_4", this.projectile.getCenterPosition());
               return;
            }
         } else {
            this.projectile.getPosition().add(dir);
         }
      }
   }

}
