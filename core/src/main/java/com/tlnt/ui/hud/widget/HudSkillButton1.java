package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.Settings;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.item.Item;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.widget.ShapeButton;

public final class HudSkillButton1 extends ShapeButton {
   public int slotIndex = 1;
   public Item skill;

   public HudSkillButton1(int slotIndex, RenderContext renderContext) {
      super(renderContext);
      this.setSize(96.0F, 96.0F);
      this.applyLayout();
      this.addListener(new HudSkillDepositClickListener(this));
   }

   public final void applyLayout() {
      boolean isIOS = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.iOS;
      float posX = (float)(WorldConfig.VIEWPORT_WIDTH - (isIOS ? 592 : 482)) + com.tlnt.core.HudLayoutConfig.rightOffsetX(isIOS);
      this.setPosition(posX, 240.0F + com.tlnt.core.HudLayoutConfig.rightOffsetY(isIOS), 20);
   }

   public final void setSkill(Item skill) {
      this.skill = skill;
   }

   public final void activateSkill() {
      ServerPacketSender.getInstance().sendSwapItems(Settings.pendingQuickSlotItemId, this.slotIndex);
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (!Settings.assigningStaminaFoodSlot) {
         if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.LIGHT_GRAY);
         }

         super.renderContext
            .drawTextureSized(TextureAsset.obtain("ui/35"), this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
         if (this.skill != null && this.skill.template != null) {
            float iconSz = this.getWidth() * 0.62F;
            super.renderContext
               .drawTextureSized(
                  TextureAsset.obtain(this.skill.template.iconPath),
                  this.getX() + this.getWidth() / 2.0F,
                  this.getY() + this.getHeight() / 2.0F,
                  iconSz,
                  iconSz,
                  Anchor.CENTER
               );
            super.renderContext
               .drawText(
                  FontManager.DEFAULT_FONT,
                  this.skill.quantity + "",
                  this.getX() + this.getWidth() / 2.0F,
                  this.getY() + 20.0F,
                  Anchor.BOTTOM_CENTER,
                  20.0F,
                  Color.WHITE
               );
         }

         super.renderContext.resetBatchColor();
      }
   }

}
