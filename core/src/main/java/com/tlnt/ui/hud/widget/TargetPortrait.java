package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.DeformableSprite;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.world.entity.player.PlayerEntity;

public final class TargetPortrait extends ShapeButton {
   public TextureAsset frameTexture;
   public DeformableSprite hpArcSprite;
   public TextureAsset avatarFrameTexture;
   public TextureAsset hpBarBg;
   public TextureAsset hpBarFill;
   public TextureAsset mpBarFill;
   public TextureAsset expBarFill;
   private float trailHpRatio = -1.0F;
   private final Color shadowColor = new Color(0.08F, 0.04F, 0.02F, 0.85F);
   private final Color nameColor = Color.valueOf("FFF6DC");
   private final Color trailBarColor = new Color(1.0F, 0.86F, 0.52F, 0.85F);

   public TargetPortrait(RenderContext renderContext) {
      super(renderContext);
      this.frameTexture = TextureAsset.obtain("ui/3");
      this.hpArcSprite = new DeformableSprite(TextureAsset.obtain("ui/2").getRegion());
      this.avatarFrameTexture = TextureAsset.obtain("ui/1");
      this.hpBarBg = TextureAsset.obtain("ui/4");
      this.hpBarFill = TextureAsset.obtain("ui/5");
      this.mpBarFill = TextureAsset.obtain("ui/6");
      this.expBarFill = TextureAsset.obtain("ui/7");
      this.setSize(430.0F, 168.0F);
      boolean isIOS = Gdx.app.getType() == Application.ApplicationType.iOS;
      float posX = isIOS ? 35.0F : 9.0F;
      float posY = (float)(WorldConfig.VIEWPORT_HEIGHT - (isIOS ? 30 : 10));
      this.setPosition(posX, posY, 10);
      this.addListener(new OpenWelfareWindowListener(this));
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (PlayerEntity.getInstance() != null && PlayerEntity.getInstance().POOL2 != null) {
         float expAngle = 360.0F * ((float)PlayerEntity.getInstance().POOL2.currentExp / (float)PlayerEntity.getInstance().POOL2.maxExp);
         if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.LIGHT_GRAY);
         }

         super.renderContext.drawTexture(this.frameTexture, this.getX(), this.getY() + 33.0F, Anchor.BOTTOM_LEFT);
         super.renderContext.drawRadialSprite(this.hpArcSprite, this.getX() + 11.0F, this.getY() + 43.0F, 115.0F, 115.0F, Anchor.BOTTOM_LEFT, expAngle);
         super.renderContext.drawTexture(this.avatarFrameTexture, this.getX() + 15.0F, this.getY() + 47.0F, Anchor.BOTTOM_LEFT);
         super.renderContext
            .drawTexture(TextureAsset.obtain(PlayerEntity.getInstance().POOL2.avatarTexture), this.getX() + 15.0F, this.getY() + 47.0F, Anchor.BOTTOM_LEFT);
         super.renderContext.drawTexture(this.hpBarBg, this.getX() + 3.0F, this.getY(), Anchor.BOTTOM_LEFT);
         super.renderContext
            .drawText(
               FontManager.PLAIN_FONT, PlayerEntity.getInstance().POOL2.level + "", this.getX() + 68.0F, this.getY() + 25.0F, Anchor.CENTER, 18.0F, Color.WHITE
            );
         RenderContext ctx = super.renderContext;
         TextureAsset fillTexture = this.hpBarFill;
         float barX = this.getX() + 141.0F;
         float barY = this.getY() + 108.0F;
         float actualHpRatio = Math.max(0.0F, Math.min(1.0F, PlayerEntity.getInstance().POOL2.getHpRatio()));
         if (this.trailHpRatio < 0.0F || actualHpRatio > this.trailHpRatio) {
            this.trailHpRatio = actualHpRatio;
         } else if (this.trailHpRatio > actualHpRatio) {
            this.trailHpRatio = Math.max(actualHpRatio, this.trailHpRatio - Gdx.graphics.getDeltaTime() * 0.65F);
         }
         if (this.trailHpRatio > actualHpRatio + 0.004F) {
            float trailW = (float)this.hpBarFill.getWidth() * this.trailHpRatio;
            ctx.getShapeDrawer().drawFilledRectangle(barX + 1.0F, barY + 2.0F, Math.max(0.0F, trailW - 2.0F), Math.max(1.0F, (float)this.hpBarFill.getHeight() - 4.0F), this.trailBarColor);
         }
         ctx.drawTextureCropped(
            fillTexture,
            barX,
            barY,
            Anchor.BOTTOM_LEFT,
            0,
            0,
            (int)((float)this.hpBarFill.getWidth() * actualHpRatio),
            this.hpBarFill.getHeight()
         );
         ctx = super.renderContext;
         fillTexture = this.mpBarFill;
         barX = this.getX() + 141.0F;
         barY = this.getY() + 71.0F;
         ctx.drawTextureCropped(
            fillTexture,
            barX,
            barY,
            Anchor.BOTTOM_LEFT,
            0,
            0,
            (int)((float)this.mpBarFill.getWidth() * PlayerEntity.getInstance().POOL2.getMpRatio()),
            this.mpBarFill.getHeight()
         );
         super.renderContext
            .drawTextureCropped(
               this.expBarFill,
               this.getX() + 141.0F,
               this.getY() + 52.0F,
               Anchor.BOTTOM_LEFT,
               0,
               0,
               (int)((float)this.expBarFill.getWidth() * PlayerEntity.getInstance().POOL2.getActivityPointsRatio()),
               this.expBarFill.getHeight()
            );
         String charName = PlayerEntity.getInstance().getCharacterName();
         super.renderContext.drawText(FontManager.DEFAULT_FONT, charName, this.getX() + 144.5F, this.getY() + 142.5F, Anchor.BOTTOM_LEFT, 20.0F, this.shadowColor);
         super.renderContext.drawText(FontManager.DEFAULT_FONT, charName, this.getX() + 143.0F, this.getY() + 144.0F, Anchor.BOTTOM_LEFT, 20.0F, this.nameColor);
         String hpText = PlayerEntity.getInstance().POOL2.currentHp + "/" + PlayerEntity.getInstance().POOL2.maxHp;
         super.renderContext.drawText(FontManager.DEFAULT_FONT, hpText, this.getX() + 280.5F, this.getY() + 111.5F, Anchor.BOTTOM_CENTER, 17.0F, this.shadowColor);
         super.renderContext.drawText(FontManager.DEFAULT_FONT, hpText, this.getX() + 279.0F, this.getY() + 113.0F, Anchor.BOTTOM_CENTER, 17.0F, Color.WHITE);
         String mpText = PlayerEntity.getInstance().POOL2.currentMp + "/" + PlayerEntity.getInstance().POOL2.maxMp;
         super.renderContext.drawText(FontManager.DEFAULT_FONT, mpText, this.getX() + 272.5F, this.getY() + 74.5F, Anchor.BOTTOM_CENTER, 17.0F, this.shadowColor);
         super.renderContext.drawText(FontManager.DEFAULT_FONT, mpText, this.getX() + 271.0F, this.getY() + 76.0F, Anchor.BOTTOM_CENTER, 17.0F, Color.WHITE);
         super.renderContext.resetBatchColor();
      }
   }

}
