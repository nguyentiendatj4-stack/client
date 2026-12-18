package com.tlnt.world.entity.player.component;

import com.tlnt.core.Settings;
import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.model.title.TitleData;
import com.tlnt.world.entity.player.PlayerEntity;
import com.tlnt.world.skeleton.SpineSkeletonComponent;

/**
 * Sun / Moon Seal title halo around the character (port of decompiled C3495): skeleton {@code skeletons/vfxs/aura_fx},
 * animation = the title's {@code texture_key} column ("sun" / "moon"), looping. Rendered behind the character body
 * ({@code owner.getRenderOrder() - 10.0F}) and hidden when there is no title or {@link Settings#hideAura} is enabled.
 */
public final class TitleAuraEffect extends SpineSkeletonComponent {
   private final PlayerEntity owner;
   private String playing;
   private String requested;

   public TitleAuraEffect(PlayerEntity owner) {
      super(owner.getEntity());
      this.owner = owner;
      // Draw behind the character body (6,000,000) and above mobs/props/ground shadow (<= 5,500,000).
      this.setRenderOrder(owner.getRenderOrder() - 10.0F);
      this.autoFlipEnabled = false;
      this.requestLayerChange("skeletons/vfxs/aura_fx", 0.25F, new SkeletonLoader.AnimationMixConfig(0.2F));
      this.setEnabled(false);
   }

   /** Called after every stats block read: enable / change / disable according to the current title. */
   public void refresh() {
      TitleData title = this.owner.POOL2 == null ? null : this.owner.POOL2.titleData;
      String anim = title == null || title.auraAnimation == null || title.auraAnimation.isEmpty() ? null : title.auraAnimation;
      if (anim == null) {
         this.playing = null;
         this.requested = null;
         this.pendingAnimation.clear();
         this.setEnabled(false);
         return;
      }
      this.requested = anim;
      this.setEnabled(true);
      this.startRequestedAnimation();
   }

   /** The skeleton loads asynchronously; keep the request until the animation can actually be played. */
   @Override
   public void lateUpdate(float delta) {
      if (this.owner != null && this.owner.mountRide != null && this.owner.mountRide.isRiding()) {
         float rx = this.owner.mountRide.getCurrentRiderOffsetX();
         float ry = Math.max(0.0F, this.owner.mountRide.getCurrentRiderOffsetY() - 0.12F);
         this.setRenderOrder(this.owner.getRenderOrder() - 2.0F);
         this.setSkeletonOffset(rx, ry);
      } else {
         if (this.owner != null) {
            this.setRenderOrder(this.owner.getRenderOrder() - 10.0F);
         }
         this.setSkeletonOffset(0.0F, 0.0F);
      }
      super.lateUpdate(delta);
      this.startRequestedAnimation();
      boolean hidden = Settings.hideAura
            || (this.owner != null && !this.owner.isLocalPlayer()
               && (Settings.hideOtherPlayers || Settings.shouldThrottleOtherPlayerFx()));
      this.setVisible(!hidden);
   }

   private void startRequestedAnimation() {
      if (this.requested != null && !this.requested.equals(this.playing)
            && !this.pendingLayerChange.pending && this.speed != null
            && this.playAnimation(this.requested, true, 1.0F)) {
         this.playing = this.requested;
      }
   }

   /** Object returned to the pool: turn off. */
   public void clear() {
      this.playing = null;
      this.requested = null;
      this.pendingAnimation.clear();
      this.setEnabled(false);
   }
}
