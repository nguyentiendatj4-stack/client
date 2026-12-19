package com.tlnt.ui.hud;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.tlnt.core.GameMain;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.ui.widget.BaseTable;

public final class FadeOverlay extends BaseTable {
   public float alpha;
   public float elapsedTime;
   public float duration = 0.55F;

   private String bannerMapName = "";
   private String bannerSubtitle = "";
   private float bannerElapsed = 99.0F;
   private static final float BANNER_TOTAL = 2.75F;

   private final NinePatchAsset bannerFramePatch = NinePatchAsset.obtain("ui/13", 18);
   private final Color fadeColor = new Color(0.05F, 0.03F, 0.02F, 1.0F);
   private final Color bannerTint = new Color(1.0F, 1.0F, 1.0F, 1.0F);
   private final Color titleColor = Color.valueOf("FFF3CE");
   private final Color subColor = new Color(0.95F, 0.86F, 0.64F, 0.95F);

   public FadeOverlay(RenderContext renderContext) {
      super(renderContext);
      this.setFillParent(true);
   }

   @Override
   public final void reset() {
      this.elapsedTime = 0.0F;
      this.alpha = 1.0F;
      LoginScreen ls = GameMain.instance != null ? GameMain.instance.getLoginScreen() : null;
      if (ls != null) {
         ls.active = false;
         if (ls.editorViewport != null && ls.editorViewport.POOL2 != null && !ls.editorViewport.POOL2.trim().isEmpty()) {
            this.bannerMapName = ls.editorViewport.POOL2.trim();
            int zoneId = ls.editorViewport.skeleton;
            this.bannerSubtitle = "Khu vực " + zoneId + "  -  Linh Giới Lạc Việt";
            this.bannerElapsed = 0.0F;
         }
      }
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      LoginScreen ls = GameMain.instance != null ? GameMain.instance.getLoginScreen() : null;
      if (ls != null && ls.active) {
         this.reset();
      }

      float dt = Math.min(0.1F, Gdx.graphics.getDeltaTime());

      if (this.elapsedTime <= this.duration) {
         this.elapsedTime += dt;
         this.alpha = Interpolation.pow2Out.apply(1.0F, 0.0F, Math.min(this.elapsedTime / this.duration, 1.0F));
         this.fadeColor.a = this.alpha;
         super.renderContext.drawLine(
            0.0F,
            0.0F,
            (float)WorldConfig.VIEWPORT_WIDTH,
            (float)WorldConfig.VIEWPORT_HEIGHT,
            this.fadeColor
         );
         super.renderContext.resetBatchColor();
      }

      // Cinematic Lac Viet Area Entry Banner
      if (this.bannerElapsed < BANNER_TOTAL && this.bannerMapName != null && !this.bannerMapName.isEmpty()) {
         this.bannerElapsed += dt;
         float bAlpha;
         float slideY = 0.0F;
         if (this.bannerElapsed < 0.38F) {
            float p = this.bannerElapsed / 0.38F;
            bAlpha = Interpolation.pow2Out.apply(0.0F, 1.0F, p);
            slideY = Interpolation.pow2Out.apply(18.0F, 0.0F, p);
         } else if (this.bannerElapsed > BANNER_TOTAL - 0.55F) {
            float p = Math.min(1.0F, (this.bannerElapsed - (BANNER_TOTAL - 0.55F)) / 0.55F);
            bAlpha = Interpolation.pow2In.apply(1.0F, 0.0F, p);
            slideY = Interpolation.pow2In.apply(0.0F, -10.0F, p);
         } else {
            bAlpha = 1.0F;
         }

         if (bAlpha > 0.01F) {
            float cx = (float)WorldConfig.VIEWPORT_WIDTH * 0.5F;
            float cy = (float)WorldConfig.VIEWPORT_HEIGHT - 190.0F + slideY;
            float ribbonW = 500.0F;
            float ribbonH = 88.0F;

            this.bannerTint.a = 0.94F * bAlpha;
            super.renderContext.setBatchColor(this.bannerTint);
            super.renderContext.drawNinePatch(this.bannerFramePatch, cx - ribbonW * 0.5F, cy - ribbonH * 0.5F, ribbonW, ribbonH, Anchor.BOTTOM_LEFT);
            super.renderContext.resetBatchColor();

            this.titleColor.a = bAlpha;
            this.subColor.a = 0.95F * bAlpha;
            super.renderContext.drawText(FontManager.DEFAULT_FONT, this.bannerMapName, cx, cy + 14.0F, Anchor.CENTER, 32.0F, this.titleColor);
            super.renderContext.drawText(FontManager.DEFAULT_FONT, this.bannerSubtitle, cx, cy - 18.0F, Anchor.CENTER, 19.0F, this.subColor);
            super.renderContext.resetBatchColor();
         }
      }
   }
}
