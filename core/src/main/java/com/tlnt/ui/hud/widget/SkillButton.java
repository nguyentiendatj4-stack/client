package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.skill.LearnedSkill;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.world.entity.player.PlayerEntity;

public final class SkillButton extends ShapeButton {
   public TextureAsset backgroundTexture;
   public TextureAsset iconOverlay;
   public TextureAsset frameOverlay;
   public TextureAsset selectedIndicator;
   public TextureAsset cooldownTexture;
   public LearnedSkill skill;
   public boolean isSelected;
   private float pressScale = 1.0F;
   private final Color emptySlotTint = new Color(1.0F, 1.0F, 1.0F, 0.48F);
   private final Color pressedTint = new Color(0.86F, 0.84F, 0.80F, 1.0F);

   public SkillButton(RenderContext renderContext) {
      super(renderContext);
      this.backgroundTexture = TextureAsset.obtain("ui/25");
      this.iconOverlay = TextureAsset.obtain("ui/207");
      this.frameOverlay = TextureAsset.obtain("ui/165");
      this.selectedIndicator = TextureAsset.obtain("ui/26");
      this.cooldownTexture = TextureAsset.obtain("ui/164");
      this.addListener(new SkillButtonClickListener(this));
   }

   public final void activateSkill() {
      if (this.isSelected) {
         if (this.skill != null && this.isSelected) {
            PlayerEntity.getInstance().interactionController.interact(false);
            return;
         }
      } else {
         if (this.skill == null || this.isSelected) {
            return;
         }

         ServerPacketSender.getInstance().sendSkillUse(this.skill.skill.id);
      }
   }

   public final void setSkill(LearnedSkill skill, boolean isSelected) {
      this.skill = skill;
      this.isSelected = isSelected;
   }

   public final LearnedSkill getSkill() {
      return this.skill;
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      float targetScale = this.isPressed() ? 0.92F : 1.0F;
      this.pressScale += (targetScale - this.pressScale) * Math.min(1.0F, com.badlogic.gdx.Gdx.graphics.getDeltaTime() * 18.0F);
      float w = this.getWidth() * this.pressScale;
      float h = this.getHeight() * this.pressScale;
      float drawX = this.getX() + (this.getWidth() - w) * 0.5F;
      float drawY = this.getY() + (this.getHeight() - h) * 0.5F;

      if (this.skill == null) {
         super.renderContext.setBatchColor(this.emptySlotTint);
      } else if (this.isPressed()) {
         super.renderContext.setBatchColor(this.pressedTint);
      }

      super.renderContext.drawTextureSized(this.backgroundTexture, drawX, drawY, w, h, Anchor.BOTTOM_LEFT);
      if (this.skill != null) {
         super.renderContext.beginStencilMask();
         super.renderContext
            .drawTextureSized(
               this.iconOverlay, drawX + w / 2.0F, drawY + h / 2.0F, w, h, Anchor.CENTER
            );
         super.renderContext.beginMaskedRender();
         int iconIndex;
         if (this.skill.skill.id == 1) {
            if (PlayerEntity.getInstance().POOL2.weaponType == -1) {
               iconIndex = 1;
            } else {
               iconIndex = 0;
            }
         } else {
            if (PlayerEntity.getInstance().POOL2.weaponType == -1) {
               iconIndex = 0;
            } else {
               iconIndex = PlayerEntity.getInstance().POOL2.weaponType;
            }
         }

         if (iconIndex >= 0) {
            super.renderContext
               .drawTextureSized(
                  TextureAsset.obtain(this.skill.skill.iconPaths[iconIndex]),
                  drawX + w / 2.0F,
                  drawY + h / 2.0F,
                  w,
                  h,
                  Anchor.CENTER
               );
         }

         if (this.skill.levelData != null) {
            long now = System.currentTimeMillis();
            long cooldownEnd;
            if ((cooldownEnd = this.skill.lastCastTime + (long)this.skill.levelData.cooldownMillis) > now) {
               float remainingSec = (float)(cooldownEnd - now) / 1000.0F;
               RenderContext ctx = super.renderContext;
               TextureAsset texture = this.cooldownTexture;
               float overlayX = drawX + 10.5F * this.pressScale;
               float overlayY = drawY + 12.0F * this.pressScale;
               ctx.drawTextureCropped(
                  texture,
                  overlayX,
                  overlayY,
                  Anchor.BOTTOM_LEFT,
                  0,
                  0,
                  this.cooldownTexture.getWidth(),
                  (int)((float)this.cooldownTexture.getHeight() * ((float)(cooldownEnd - now) / (float)this.skill.levelData.cooldownMillis))
               );
               String cooldownText;
               if (remainingSec >= 1.0F) {
                  cooldownText = String.valueOf((int)remainingSec);
               } else {
                  int tenths = (int)(remainingSec * 10.0F);
                  cooldownText = "0." + Math.max(0, Math.min(9, tenths));
               }

               super.renderContext
                  .drawText(
                     FontManager.DEFAULT_FONT,
                     cooldownText,
                     drawX + w / 2.0F,
                     drawY + h / 2.0F,
                     Anchor.CENTER,
                     22.0F * this.pressScale,
                     Color.WHITE
                  );
            }
         }
         super.renderContext.endStencilMask();
      }
      super.renderContext.drawTextureSized(this.frameOverlay, drawX, drawY, w, h, Anchor.BOTTOM_LEFT);
      if (this.isSelected) {
         float badgeW = w * 0.42F;
         float badgeH = h * 0.42F;
         super.renderContext.drawTextureSized(this.selectedIndicator, drawX - badgeW * 0.08F, drawY + h - badgeH * 0.88F, badgeW, badgeH, Anchor.BOTTOM_LEFT);
      }

      super.renderContext.resetBatchColor();
   }

}
