package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.DeformableSprite;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.item.Item;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.widget.ShapeButton;

public final class MpPotionSlotButton extends ShapeButton {
   public DeformableSprite cooldownSprite;
   public Item item;

   public MpPotionSlotButton(RenderContext renderContext) {
      super(renderContext);
      this.setSize(86.0F, 86.0F);
      this.applyLayout();
      this.addListener(new MpPotionSlotButtonClickListener(this));
      this.cooldownSprite = new DeformableSprite(TextureAsset.obtain("ui/27").getRegion());
      this.cooldownSprite.setColor(Color.BLACK);
   }

   public final void applyLayout() {
      boolean isIOS = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.iOS;
      float posX = (float)(WorldConfig.VIEWPORT_WIDTH - (isIOS ? 684 : 574)) + com.tlnt.core.HudLayoutConfig.rightOffsetX(isIOS);
      this.setPosition(posX, 118.0F + com.tlnt.core.HudLayoutConfig.rightOffsetY(isIOS), 20);
   }

   public final void usePotion() {
      if (!(getCooldownRatio() > 0.0F)) {
         ServerPacketSender.getInstance().sendDepositItem(4);
      }
   }

   public final void setItem(Item item) {
      this.item = item;
   }

   public final Item getItem() {
      return this.item;
   }

   public static void swapItemToSlot() {
      ServerPacketSender.getInstance().sendSwapItems(Settings.pendingQuickSlotItemId, 4);
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (!Settings.assigningMpPotionSlot) {
         if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.LIGHT_GRAY);
         }

         super.renderContext
            .drawTextureSized(TextureAsset.obtain("ui/27"), this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
         if (this.item != null && this.item.template != null) {
            float iconSz = this.getWidth() * 0.64F;
            super.renderContext
               .drawTextureSized(
                  TextureAsset.obtain(this.item.template.iconPath),
                  this.getX() + this.getWidth() / 2.0F,
                  this.getY() + this.getHeight() / 2.0F,
                  iconSz,
                  iconSz,
                  Anchor.CENTER
               );
            super.renderContext
               .drawText(
                  FontManager.DEFAULT_FONT,
                  this.item.quantity + "",
                  this.getX() + this.getWidth() / 2.0F,
                  this.getY() + 10.0F,
                  Anchor.BOTTOM_CENTER,
                  20.0F,
                  Color.WHITE
               );
         }

         super.renderContext.resetBatchColor();
         float cooldownRatio;
         if ((cooldownRatio = getCooldownRatio()) != 0.0F && this.item != null && this.item.template != null) {
            super.renderContext
               .drawRadialSprite(this.cooldownSprite, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT, 360.0F * cooldownRatio);
         }
      }
   }

   public static float getCooldownRatio() {
      long remainingMs;
      if ((remainingMs = GameState.skill2CooldownStart + (long)GameState.skill2CooldownDuration - System.currentTimeMillis()) < 0L) {
         remainingMs = 0L;
      }

      return (float)remainingMs / (float)GameState.skill2CooldownDuration;
   }

}
