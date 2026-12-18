package com.tlnt.world.groundeffect;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.tlnt.core.GameMain;
import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.engine.physics.Direction;
import com.tlnt.engine.scene.GameObject;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.thirdparty.spine.AnimationState;
import com.tlnt.world.skeleton.SpineSkeletonComponent;

/**
 * Pooled one-shot world VFX actor supporting any Spine 3.8 VFX skeleton (elemental mob slashes,
 * fire/water/dark/nature/ice/lightning/earth boss AoE bursts). Auto-releases on completion or safety timeout.
 */
public final class ElementalBurstEffect extends GameObject {
   private static final Array<ElementalBurstEffect> ACTIVE = new Array<>();
   private static final Pool<ElementalBurstEffect> POOL = new Pool<ElementalBurstEffect>(12, 48) {
      @Override
      protected ElementalBurstEffect newObject() {
         return new ElementalBurstEffect(GameMain.instance.getLoginScreen());
      }

      @Override
      public void free(ElementalBurstEffect obj) {
         obj.setActive(false);
         ACTIVE.removeValue(obj, true);
         super.free(obj);
      }

      @Override
      public ElementalBurstEffect obtain() {
         ElementalBurstEffect obj = super.obtain();
         obj.setActive(true);
         if (!ACTIVE.contains(obj, true)) {
            ACTIVE.add(obj);
         }
         return obj;
      }
   };

   public final SpineSkeletonComponent skeleton;
   private float lifeTimer;
   private String wantedSkeleton;
   private float loadedBaseScale = 0.25F;

   public ElementalBurstEffect(LoginScreen screen) {
      super(screen);
      this.skeleton = new SpineSkeletonComponent(this.getEntity());
      this.skeleton.setRenderOrder(1.08E7F);
      this.skeleton.addAnimationListener(new AnimationState.AnimationStateAdapter() {
         @Override
         public void complete(AnimationState.TrackEntry entry) {
            if (ElementalBurstEffect.this.isActive()) {
               POOL.free(ElementalBurstEffect.this);
            }
         }
      });
   }

   /** Spawn a one-shot elemental VFX burst at world position (x, y). */
   public static void spawn(String skeletonPath, String animName, float x, float y, Direction dir, float scale, Color tint) {
      if (GameMain.instance == null || GameMain.instance.getLoginScreen() == null || skeletonPath == null) {
         return;
      }
      ElementalBurstEffect fx = POOL.obtain();
      fx.lifeTimer = 1.6F;
      fx.teleportTo(x, y);
      fx.setDirection(dir != null ? dir : Direction.RIGHT);
      fx.skeleton.autoFlipEnabled = true;
      fx.skeleton.setTintColor(tint != null ? tint : Color.WHITE);

      String anim = (animName == null || animName.isEmpty()) ? "default" : animName;
      boolean sameRig = skeletonPath.equals(fx.wantedSkeleton);

      if (!sameRig) {
         fx.wantedSkeleton = skeletonPath;
         fx.loadedBaseScale = Math.max(0.05F, scale);
         fx.skeleton.setScaleMultiplier(1.0F);
         fx.skeleton.clearPendingRequests();
         fx.skeleton.requestLayerChange(skeletonPath, fx.loadedBaseScale, new SkeletonLoader.AnimationMixConfig(0.0F));
         // Pending animation will execute right after the rig finishes loading
         fx.skeleton.playAnimation(anim, false, 1.0F);
      } else {
         fx.skeleton.setScaleMultiplier(scale / Math.max(0.05F, fx.loadedBaseScale));
         fx.skeleton.playAnimationWithFallback(anim, "default", "burst", false, 1.0F);
      }
   }

   @Override
   public void update(float delta) {
      if (!this.isActive()) {
         return;
      }
      this.lifeTimer -= delta;
      if (this.lifeTimer <= 0.0F) {
         POOL.free(this);
      }
   }

   public static void clearAll() {
      for (int i = ACTIVE.size - 1; i >= 0; i--) {
         POOL.free(ACTIVE.get(i));
      }
      ACTIVE.clear();
   }

   @Override
   public void dispose() {
   }
}
