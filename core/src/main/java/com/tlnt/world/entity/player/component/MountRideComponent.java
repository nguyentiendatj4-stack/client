package com.tlnt.world.entity.player.component;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.tlnt.core.Settings;
import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.model.mount.MountCatalog;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.thirdparty.spine.AnimationState;
import com.tlnt.thirdparty.spine.Bone;
import com.tlnt.world.entity.player.PlayerEntity;
import com.tlnt.world.skeleton.SpineSkeletonComponent;

/**
 * In-world Mount renderer attached to every {@link PlayerEntity}.
 * <ul>
 *   <li>{@link MountCatalog#MODE_RIDE}: renders the active mount directly beneath the rider (renderOrder = player - 5)
 *       and lifts the rider's {@link TransparentBodyOverlay} cleanly onto the beast's saddle height.</li>
 *   <li>{@link MountCatalog#MODE_FOLLOW}: renders the mount trotting slightly behind the player with zero rider lift.</li>
 *   <li>{@link MountCatalog#MODE_REST}: hides the mount and resets rider offset to (0, 0).</li>
 * </ul>
 */
public final class MountRideComponent extends SpineSkeletonComponent {
   private final PlayerEntity owner;
   private byte mode = MountCatalog.MODE_REST;
   private int skinId = 1;
   private String loadedSkeleton;
   private String loadedSkin;
   private String currentAnim;
   private float lastOwnerX;
   private float lastOwnerY;
   private boolean hasLastPos;
   private float moveGraceTimer;
   private float bobPhase;
   private boolean wasAirborne;
   private boolean lastRidingState;
   private float currentRiderOffsetX;
   private float currentRiderOffsetY;
   private Bone cachedHipBone;
   private Object cachedHipOwner;

   // Zero-allocation locomotion VFX pools: soft radial dust/ember puffs + tapered anime wind speed-streaks
   private static final int MAX_PUFFS = 28;
   private static final int MAX_STREAKS = 12;
   private final float[] puffX = new float[MAX_PUFFS];
   private final float[] puffY = new float[MAX_PUFFS];
   private final float[] puffVx = new float[MAX_PUFFS];
   private final float[] puffVy = new float[MAX_PUFFS];
   private final float[] puffAge = new float[MAX_PUFFS];
   private final float[] puffLife = new float[MAX_PUFFS];
   private final float[] puffR0 = new float[MAX_PUFFS];
   private final float[] puffR1 = new float[MAX_PUFFS];
   private int puffCursor;

   private final float[] streakX = new float[MAX_STREAKS];
   private final float[] streakY = new float[MAX_STREAKS];
   private final float[] streakVx = new float[MAX_STREAKS];
   private final float[] streakLen = new float[MAX_STREAKS];
   private final float[] streakAge = new float[MAX_STREAKS];
   private final float[] streakLife = new float[MAX_STREAKS];
   private int streakCursor;

   private float dustSpawnTimer;
   private float streakSpawnTimer;
   private final Color vfxInner = new Color();
   private final Color vfxOuter = new Color();

   public MountRideComponent(PlayerEntity owner) {
      super(owner.getEntity());
      this.owner = owner;
      // Draw behind the player body (6,000,000) and above TitleAuraEffect (5,999,990) & ground shadow.
      this.setRenderOrder(owner.getRenderOrder() - 5.0F);
      this.autoFlipEnabled = true;
      this.setEnabled(false);
   }

   public void applyVisual(byte newMode, int newSkinId) {
      if (newMode < MountCatalog.MODE_REST || newMode > MountCatalog.MODE_RIDE) {
         newMode = MountCatalog.MODE_REST;
      }
      MountCatalog.SkinDef def = MountCatalog.skin(newSkinId);
      this.mode = newMode;
      this.skinId = def.id;

      if (this.mode == MountCatalog.MODE_REST || this.owner.isMountClass()) {
         this.setEnabled(false);
         this.applyRiderSeatOffset(0.0F, 0.0F);
         this.syncRiderPoseIfChanged();
         return;
      }

      boolean needSkeletonReload = !def.skeletonPath.equals(this.loadedSkeleton);
      boolean needSkinReload = needSkeletonReload || !def.skinName.equals(this.loadedSkin);
      if (needSkeletonReload) {
         this.clearPendingRequests();
         this.loadedSkeleton = def.skeletonPath;
         this.loadedSkin = def.skinName;
         this.currentAnim = null;
         SkeletonLoader.AnimationMixConfig mixConfig = new SkeletonLoader.AnimationMixConfig(0.10F);
         this.requestLayerChange(def.skeletonPath, def.worldScale, mixConfig, def.skinName);
      } else if (needSkinReload) {
         this.loadedSkin = def.skinName;
         this.setSkins(def.skinName);
      }

      this.setEnabled(true);
      this.updateSeatAndOffsets(0.0F, false);
      this.syncRiderPoseIfChanged();
   }

   public boolean isRiding() {
      return this.mode == MountCatalog.MODE_RIDE
            && this.owner != null
            && !this.owner.isDead()
            && !this.owner.isMountClass();
   }

   public byte getMode() {
      return this.mode;
   }

   public int getSkinId() {
      return this.skinId;
   }

   public float getRiderLiftY() {
      if (!this.isRiding()) {
         return 0.0F;
      }
      MountCatalog.SkinDef def = MountCatalog.skin(this.skinId);
      // Account for seated hip drop (~0.12 world units) so overhead name/HP bar stays snug above the rider's head
      return Math.max(0.0F, def.seatOffsetY + def.mountOffsetY - 0.12F);
   }

   public float getCurrentRiderOffsetX() {
      return this.currentRiderOffsetX;
   }

   public float getCurrentRiderOffsetY() {
      return this.currentRiderOffsetY;
   }

   @Override
   public void lateUpdate(float delta) {
      if (this.owner == null) {
         return;
      }
      boolean deadOrHidden = this.mode == MountCatalog.MODE_REST || this.owner.isDead() || this.owner.isMountClass();
      if (deadOrHidden) {
         this.applyRiderSeatOffset(0.0F, 0.0F);
         this.syncRiderPoseIfChanged();
         this.setVisible(false);
         return;
      }

      Vector2 pos = this.owner.getPosition();
      float horizSpeed = 0.0F;
      if (this.hasLastPos && delta > 0.0001F) {
         float dx = Math.abs(pos.x - this.lastOwnerX);
         float dy = Math.abs(pos.y - this.lastOwnerY);
         horizSpeed = dx / delta;
         if (dx > 0.006F || dy > 0.014F) {
            this.moveGraceTimer = 0.12F;
         }
      }
      this.lastOwnerX = pos.x;
      this.lastOwnerY = pos.y;
      this.hasLastPos = true;

      boolean moving = false;
      if (this.moveGraceTimer > 0.0F) {
         this.moveGraceTimer = Math.max(0.0F, this.moveGraceTimer - delta);
         moving = true;
      }

      com.tlnt.engine.physics.AnimationState ownerState = this.owner.getAnimationState();
      boolean jumping = ownerState == com.tlnt.engine.physics.AnimationState.JUMP;
      boolean falling = ownerState == com.tlnt.engine.physics.AnimationState.FALL;
      boolean airborne = jumping || falling;
      if (ownerState == com.tlnt.engine.physics.AnimationState.MOVE) {
         moving = true;
      }

      MountCatalog.SkinDef def = MountCatalog.skin(this.skinId);

      // Tactile landing squash + ground impact dust burst when mounts touch down from a jump/fall
      if (this.wasAirborne && !airborne && !def.flying) {
         this.triggerSquashStretch(1.06F, 0.93F, 0.16F);
         this.spawnLandingBurst(pos.x, pos.y);
      }
      this.wasAirborne = airborne;

      // Emit gallop dust / phoenix embers + wind speed-streaks when riding or trotting
      this.updateLocomotionVfx(delta, pos.x, pos.y, moving, airborne, horizSpeed, def);

      String wantAnim;
      boolean wantLoop = true;
      float targetSpeed = 1.0F;
      if (jumping) {
         wantAnim = "jump";
         wantLoop = false;
         targetSpeed = 1.05F;
      } else if (falling) {
         wantAnim = "fall";
         wantLoop = true;
         targetSpeed = 1.0F;
      } else if (moving) {
         wantAnim = def.flying ? "fly" : "run";
         wantLoop = true;
         // Match stride cadence subtly to real travel velocity for lively, non-sliding ground contact
         targetSpeed = Math.max(1.04F, Math.min(1.24F, 0.96F + horizSpeed * 0.032F));
      } else {
         // Both ground mounts and Hawk now have dedicated silky 25-frame breathing / hovering "idle"
         wantAnim = "idle";
         wantLoop = true;
         targetSpeed = 1.0F;
      }

      if (!this.pendingLayerChange.pending && this.speed != null) {
         if (!wantAnim.equals(this.currentAnim)) {
            if (this.playAnimation(wantAnim, wantLoop, targetSpeed)) {
               this.currentAnim = wantAnim;
            } else if ((jumping || falling) && this.playAnimation(def.flying ? "fly" : "run", true, 1.08F)) {
               this.currentAnim = def.flying ? "fly" : "run";
            } else if (!"idle".equals(wantAnim) && this.playAnimation("idle", true, 1.0F)) {
               this.currentAnim = "idle";
            }
         } else if (this.active != null && (moving && !airborne)) {
            AnimationState.TrackEntry entry = this.active.getCurrent(0);
            if (entry != null) {
               entry.setTimeScale(targetSpeed);
            }
         }
      }

      boolean hiddenBySettings = !this.owner.isLocalPlayer() && (Settings.hideOtherPlayers || this.owner.isStealthed);
      this.setVisible(!hiddenBySettings);
      if (this.owner.isLocalPlayer() && this.owner.isStealthed) {
         this.setTintAlpha(1.0F, 1.0F, 1.0F, 0.25F);
      } else {
         this.setTintAlpha(1.0F, 1.0F, 1.0F, 1.0F);
      }

      // Tick mount skeleton first so live hip bone displacement is fresh for rider saddle lock!
      this.updateMountOffsetOnly(delta, moving);
      super.lateUpdate(delta);
      this.updateSeatAndOffsets(delta, moving);
      this.syncRiderPoseIfChanged();
   }

   private void updateMountOffsetOnly(float delta, boolean moving) {
      MountCatalog.SkinDef def = MountCatalog.skin(this.skinId);
      float dirX = this.owner.getDirection().vector.x;
      if (dirX == 0.0F) {
         dirX = 1.0F;
      }
      if (this.mode == MountCatalog.MODE_RIDE) {
         this.setSkeletonOffset(0.0F, def.mountOffsetY);
      } else if (this.mode == MountCatalog.MODE_FOLLOW) {
         this.setSkeletonOffset(-dirX * 1.15F, def.mountOffsetY);
      } else {
         this.setSkeletonOffset(0.0F, 0.0F);
      }
   }

   private void updateSeatAndOffsets(float delta, boolean moving) {
      MountCatalog.SkinDef def = MountCatalog.skin(this.skinId);
      float dirX = this.owner.getDirection().vector.x;
      if (dirX == 0.0F) {
         dirX = 1.0F;
      }
      if (this.mode == MountCatalog.MODE_RIDE) {
         float liveDx = 0.0F;
         float liveDy = 0.0F;
         boolean syncedToHip = false;
         if (this.speed != null && !this.pendingLayerChange.pending) {
            if (this.cachedHipOwner != this.speed) {
               this.cachedHipOwner = this.speed;
               this.cachedHipBone = null;
               for (int i = 0; i < this.speed.bones.size; i++) {
                  Bone b = this.speed.bones.get(i);
                  if (b != null && b.data != null && "hip".equals(b.data.name)) {
                     this.cachedHipBone = b;
                     break;
                  }
               }
            }
            Bone hip = this.cachedHipBone;
            if (hip != null) {
               float parentScaleY = hip.parent != null ? Math.abs(hip.parent.d) : Math.abs(this.speed.scaleY);
               float parentScaleX = hip.parent != null ? hip.parent.a : this.speed.scaleX;
               liveDy = (hip.y - hip.data.y) * parentScaleY;
               liveDx = (hip.x - hip.data.x) * parentScaleX;
               liveDy = Math.max(-0.14F, Math.min(0.20F, liveDy));
               liveDx = Math.max(-0.07F, Math.min(0.07F, liveDx));
               syncedToHip = true;
            }
         }
         if (!syncedToHip) {
            this.bobPhase += delta * (moving ? 11.2F : 3.5F);
            liveDy = (float) Math.sin(this.bobPhase) * (moving ? 0.032F : 0.012F);
         }
         this.setSkeletonOffset(0.0F, def.mountOffsetY);
         this.applyRiderSeatOffset(dirX * def.seatOffsetX + liveDx, def.seatOffsetY + def.mountOffsetY + liveDy);
      } else if (this.mode == MountCatalog.MODE_FOLLOW) {
         // Follow slightly behind the character's back
         this.setSkeletonOffset(-dirX * 1.15F, def.mountOffsetY);
         this.applyRiderSeatOffset(0.0F, 0.0F);
      } else {
         this.setSkeletonOffset(0.0F, 0.0F);
         this.applyRiderSeatOffset(0.0F, 0.0F);
      }
   }

   private void applyRiderSeatOffset(float xOffset, float yOffset) {
      this.currentRiderOffsetX = xOffset;
      this.currentRiderOffsetY = yOffset;
      if (this.owner == null) {
         return;
      }
      boolean riding = this.isRiding();
      // Sync rider body + every player-attached aura/VFX immediately (zero 1-frame lag during gallop/jump!)
      this.syncComponentOffset(this.owner.movementComponent, xOffset, yOffset);
      this.syncComponentOffset(this.owner.target2, xOffset, yOffset);
      this.syncComponentOffset(this.owner.secondaryWeaponEffect, xOffset, yOffset);
      this.syncComponentOffset(this.owner.weakenEffect, xOffset, yOffset);
      this.syncComponentOffset(this.owner.burnEffect, xOffset, yOffset);
      this.syncComponentOffset(this.owner.rootEffect, xOffset, yOffset);
      this.syncComponentOffset(this.owner.iceSpikeEffect, xOffset, yOffset);
      this.syncComponentOffset(this.owner.reviveEffect, xOffset, yOffset);
      if (this.owner.titleAura != null) {
         // Center Sun/Moon halo directly behind the seated rider's torso (-0.12F matches seated hip drop)
         // and render it above the mount (-5.0F) and right behind the rider's body (0.0F)!
         float auraY = riding ? Math.max(0.0F, yOffset - 0.12F) : 0.0F;
         this.owner.titleAura.setRenderOrder(this.owner.getRenderOrder() - (riding ? 2.0F : 10.0F));
         this.syncComponentOffset(this.owner.titleAura, riding ? xOffset : 0.0F, auraY);
      }
   }

   private void syncComponentOffset(SpineSkeletonComponent comp, float xOffset, float yOffset) {
      if (comp == null) {
         return;
      }
      comp.setSkeletonOffset(xOffset, yOffset);
      if (comp.speed != null && this.owner != null) {
         Vector2 pos = this.owner.getPosition();
         comp.speed.setPosition(pos.x + xOffset, pos.y + yOffset);
         comp.speed.updateWorldTransform(com.tlnt.thirdparty.spine.Skeleton.Physics.NONE);
         if (comp.projectile != null) {
            comp.projectile.update(comp.speed, true);
         }
      }
   }

   private void syncRiderPoseIfChanged() {
      boolean nowRiding = this.isRiding();
      if (nowRiding == this.lastRidingState) {
         return;
      }
      this.lastRidingState = nowRiding;
      if (this.owner == null || this.owner.movementComponent == null || this.owner.isDead()) {
         return;
      }
      com.tlnt.engine.physics.AnimationState st = this.owner.getAnimationState();
      if (st == null) {
         return;
      }
      switch (st) {
         case IDLE:
            this.playRiderLocomotion(nowRiding, "ride_idle", "idle", true);
            break;
         case MOVE:
            this.playRiderLocomotion(nowRiding, "ride_run", "run", true);
            break;
         case JUMP:
            this.playRiderLocomotion(nowRiding, "ride_jump", "jump", false);
            break;
         case FALL:
            this.playRiderLocomotion(nowRiding, "ride_fall", "fall", false);
            break;
         default:
            break;
      }
   }

   public void playRiderLocomotion(boolean riding, String rideAnim, String normalAnim, boolean loop) {
      if (this.owner == null || this.owner.movementComponent == null) {
         return;
      }
      if (!riding) {
         this.owner.movementComponent.playAnimation(normalAnim, loop, 1.0F);
         return;
      }
      if (this.owner.movementComponent.speed == null || this.owner.movementComponent.pendingLayerChange.pending) {
         // Queue rideAnim while skeleton is still loading; do not overwrite pendingAnimation with normalAnim!
         this.owner.movementComponent.playAnimation(rideAnim, loop, 1.0F);
      } else if (!this.owner.movementComponent.playAnimation(rideAnim, loop, 1.0F)) {
         this.owner.movementComponent.playAnimation(normalAnim, loop, 1.0F);
      }
   }

   /** Reset when player is returned to pool or dies. */
   public void clear() {
      this.mode = MountCatalog.MODE_REST;
      this.skinId = 1;
      this.currentAnim = null;
      this.hasLastPos = false;
      this.moveGraceTimer = 0.0F;
      this.wasAirborne = false;
      this.lastRidingState = false;
      this.cachedHipBone = null;
      this.cachedHipOwner = null;
      this.clearVfxPools();
      this.applyRiderSeatOffset(0.0F, 0.0F);
      this.setSkeletonOffset(0.0F, 0.0F);
      this.setEnabled(false);
   }

   @Override
   public void render(RenderContext ctx) {
      if (this.isVisible()) {
         this.drawPuffs(ctx);
      }
      super.render(ctx);
      if (this.isVisible()) {
         this.drawWindStreaks(ctx);
      }
   }

   private void clearVfxPools() {
      for (int i = 0; i < MAX_PUFFS; i++) {
         this.puffLife[i] = 0.0F;
      }
      for (int i = 0; i < MAX_STREAKS; i++) {
         this.streakLife[i] = 0.0F;
      }
      this.dustSpawnTimer = 0.0F;
      this.streakSpawnTimer = 0.0F;
   }

   private void updateLocomotionVfx(float delta, float x, float y, boolean moving, boolean airborne,
         float horizSpeed, MountCatalog.SkinDef def) {
      for (int i = 0; i < MAX_PUFFS; i++) {
         if (this.puffLife[i] > 0.0F) {
            this.puffAge[i] += delta;
            if (this.puffAge[i] >= this.puffLife[i]) {
               this.puffLife[i] = 0.0F;
            } else {
               this.puffX[i] += this.puffVx[i] * delta;
               this.puffY[i] += this.puffVy[i] * delta;
               this.puffVx[i] *= (1.0F - Math.min(0.9F, delta * 3.8F));
               this.puffVy[i] *= (1.0F - Math.min(0.9F, delta * 2.4F));
            }
         }
      }
      for (int i = 0; i < MAX_STREAKS; i++) {
         if (this.streakLife[i] > 0.0F) {
            this.streakAge[i] += delta;
            if (this.streakAge[i] >= this.streakLife[i]) {
               this.streakLife[i] = 0.0F;
            } else {
               this.streakX[i] += this.streakVx[i] * delta;
            }
         }
      }

      if (!moving || this.mode == MountCatalog.MODE_REST) {
         return;
      }
      float dirX = this.owner.getDirection().vector.x;
      if (dirX == 0.0F) {
         dirX = 1.0F;
      }
      float baseX = x + (this.mode == MountCatalog.MODE_FOLLOW ? -dirX * 1.15F : 0.0F);
      float baseY = y + def.mountOffsetY;

      // Ground gallop dust puffs OR Phoenix wing ember wisps while flying
      this.dustSpawnTimer -= delta;
      if (this.dustSpawnTimer <= 0.0F && (def.flying || !airborne)) {
         this.dustSpawnTimer = def.flying ? 0.085F : (this.skinId == 7 ? 0.11F : 0.075F);
         if (def.flying) {
            // Soft golden-crimson phoenix feather embers trailing off wings
            this.spawnPuff(
                  baseX - dirX * MathUtils.random(0.18F, 0.55F),
                  baseY + MathUtils.random(0.28F, 0.78F),
                  -dirX * MathUtils.random(0.8F, 1.8F),
                  MathUtils.random(-0.25F, 0.45F),
                  MathUtils.random(0.26F, 0.40F),
                  0.055F, 0.135F);
         } else {
            // Crisp ground gallop hoof dust kick-up behind hooves
            float heavyScale = (this.skinId == 7 || this.skinId == 4) ? 1.30F : 1.0F;
            this.spawnPuff(
                  baseX - dirX * MathUtils.random(0.10F, 0.52F),
                  baseY + MathUtils.random(0.02F, 0.09F),
                  -dirX * MathUtils.random(0.75F, 1.65F),
                  MathUtils.random(0.32F, 0.72F),
                  MathUtils.random(0.28F, 0.42F),
                  0.08F * heavyScale, 0.24F * heavyScale);
            if (MathUtils.randomBoolean(0.45F)) {
               this.spawnPuff(
                     baseX - dirX * MathUtils.random(0.24F, 0.62F),
                     baseY + MathUtils.random(0.03F, 0.12F),
                     -dirX * MathUtils.random(0.45F, 1.15F),
                     MathUtils.random(0.20F, 0.50F),
                     MathUtils.random(0.24F, 0.36F),
                     0.06F * heavyScale, 0.18F * heavyScale);
            }
         }
      }

      // Tapered anime wind speed-lines when riding rapidly
      if (this.mode == MountCatalog.MODE_RIDE && horizSpeed > 0.75F) {
         this.streakSpawnTimer -= delta;
         if (this.streakSpawnTimer <= 0.0F) {
            this.streakSpawnTimer = 0.065F;
            float sy = baseY + MathUtils.random(0.18F, def.flying ? 0.92F : 0.72F);
            float sx = baseX + dirX * MathUtils.random(-0.15F, 0.45F);
            this.spawnStreak(sx, sy, -dirX * MathUtils.random(2.4F, 4.2F),
                  dirX * MathUtils.random(0.42F, 0.88F), MathUtils.random(0.16F, 0.25F));
         }
      }
   }

   private void spawnLandingBurst(float x, float y) {
      float heavy = (this.skinId == 7 || this.skinId == 4) ? 1.35F : 1.0F;
      for (int i = 0; i < 6; i++) {
         float side = (i % 2 == 0) ? 1.0F : -1.0F;
         float spread = MathUtils.random(0.08F, 0.36F) * side;
         this.spawnPuff(
               x + spread,
               y + MathUtils.random(0.02F, 0.07F),
               side * MathUtils.random(1.1F, 2.3F) * heavy,
               MathUtils.random(0.30F, 0.78F),
               MathUtils.random(0.30F, 0.45F),
               0.09F * heavy, 0.28F * heavy);
      }
   }

   private void spawnPuff(float x, float y, float vx, float vy, float life, float r0, float r1) {
      int idx = this.puffCursor;
      this.puffCursor = (this.puffCursor + 1) % MAX_PUFFS;
      this.puffX[idx] = x;
      this.puffY[idx] = y;
      this.puffVx[idx] = vx;
      this.puffVy[idx] = vy;
      this.puffAge[idx] = 0.0F;
      this.puffLife[idx] = life;
      this.puffR0[idx] = r0;
      this.puffR1[idx] = r1;
   }

   private void spawnStreak(float x, float y, float vx, float signedLen, float life) {
      int idx = this.streakCursor;
      this.streakCursor = (this.streakCursor + 1) % MAX_STREAKS;
      this.streakX[idx] = x;
      this.streakY[idx] = y;
      this.streakVx[idx] = vx;
      this.streakLen[idx] = signedLen;
      this.streakAge[idx] = 0.0F;
      this.streakLife[idx] = life;
   }

   private void drawPuffs(RenderContext ctx) {
      ShapeDrawer sd = ctx.getShapeDrawer();
      if (sd == null) {
         return;
      }
      // Species-matched soft dust / frost / shadow / phoenix ember tint
      float cr, cg, cb, maxAlpha;
      if (this.skinId == 8) { // Hawk / Phoenix: sunlit golden-amber ember glow
         cr = 1.0F; cg = 0.76F; cb = 0.30F; maxAlpha = 0.56F;
      } else if (this.skinId == 6) { // Moon_Wolf: ethereal moonlit silver-lavender mist
         cr = 0.86F; cg = 0.82F; cb = 0.98F; maxAlpha = 0.48F;
      } else if (this.skinId == 1 || this.skinId == 3 || this.skinId == 7) { // Snow/Ice beasts: cool crisp frost-ivory dust
         cr = 0.92F; cg = 0.96F; cb = 1.0F; maxAlpha = 0.50F;
      } else { // Deer / Yak / Lion: warm sunlit earth-cream dust
         cr = 0.95F; cg = 0.90F; cb = 0.78F; maxAlpha = 0.50F;
      }

      for (int i = 0; i < MAX_PUFFS; i++) {
         float life = this.puffLife[i];
         if (life <= 0.0F) {
            continue;
         }
         float t = Math.min(1.0F, this.puffAge[i] / life);
         float easeOut = 1.0F - (1.0F - t) * (1.0F - t);
         float rx = this.puffR0[i] + (this.puffR1[i] - this.puffR0[i]) * easeOut;
         float ry = rx * 0.68F;
         float alpha = maxAlpha * (1.0F - t) * (1.0F - t * 0.35F);
         this.vfxInner.set(cr, cg, cb, alpha);
         this.vfxOuter.set(cr, cg, cb, 0.0F);
         sd.drawFilledEllipse(this.puffX[i], this.puffY[i], rx, ry, 0.0F,
               this.vfxInner.toFloatBits(), this.vfxOuter.toFloatBits());
      }
   }

   private void drawWindStreaks(RenderContext ctx) {
      ShapeDrawer sd = ctx.getShapeDrawer();
      if (sd == null) {
         return;
      }
      float cr = (this.skinId == 8) ? 1.0F : ((this.skinId == 6) ? 0.88F : 0.96F);
      float cg = (this.skinId == 8) ? 0.88F : ((this.skinId == 6) ? 0.84F : 0.98F);
      float cb = (this.skinId == 8) ? 0.58F : 1.0F;
      for (int i = 0; i < MAX_STREAKS; i++) {
         float life = this.streakLife[i];
         if (life <= 0.0F) {
            continue;
         }
         float t = Math.min(1.0F, this.streakAge[i] / life);
         float alpha = 0.44F * (1.0F - t);
         float x1 = this.streakX[i];
         float y1 = this.streakY[i];
         float x2 = x1 - this.streakLen[i] * (0.65F + 0.35F * (1.0F - t));
         this.vfxInner.set(cr, cg, cb, alpha);
         this.vfxOuter.set(cr, cg, cb, 0.0F);
         sd.drawLine(x1, y1, x2, y1, 0.026F * (1.0F - t * 0.4F), false, this.vfxInner, this.vfxOuter);
      }
   }
}
