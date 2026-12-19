package com.tlnt.ui.dialog;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.ui.widget.BaseTable;

public final class LoadingTitlePanel extends BaseTable {
   private static final String[] GAMEPLAY_TIPS = new String[]{
      "Mẹo: Câu cá gần bờ sông, ao hồ hoặc bãi biển để săn cá hiếm",
      "Mẹo: Chinh phục Cổ Tháp mỗi ngày để nhận đá cường hóa quý",
      "Mẹo: 5 hệ Vũ khí tương sinh tương khắc khi đối đầu Boss",
      "Mẹo: Dữ liệu chỉ cần tải 1 lần, lần sau vào game tức thì",
      "Mẹo: Lập tổ đội săn Boss Thế Giới để tăng sát thương & rơi đồ",
      "Mẹo: Vào Cài đặt hoặc bấm F5 để kiểm tra bản vá mới nhất"
   };

   public com.tlnt.ui.dialog.LoadingDialog loadingDialog;
   public TextureAsset backgroundTexture;
   private final NinePatchAsset progressFramePatch;
   private final TextureAsset jadeFillTexture;
   private float animTime;
   private float smoothRatio;

   private final Color titleColor = Color.valueOf("6B3410");
   private final Color statusColor = Color.valueOf("85461B");
   private final Color errorColor = Color.valueOf("B82E20");
   private final Color idleFillTint = new Color(0.75F, 0.92F, 0.88F, 0.24F);
   private final Color shimmerTint = new Color(1.0F, 0.99F, 0.90F, 0.28F);
   private final Color tipColor = new Color(0.47F, 0.26F, 0.11F, 0.95F);

   public LoadingTitlePanel(LoadingDialog loadingDialog, RenderContext renderContext) {
      super(renderContext);
      this.loadingDialog = loadingDialog;
      this.backgroundTexture = TextureAsset.obtain("ui/45");
      // Exact hand-painted bronze-gold + 4 jade gems HUD frame & jade crystal energy bar
      this.progressFramePatch = NinePatchAsset.obtain("ui/13", 16);
      this.jadeFillTexture = TextureAsset.obtain("ui/6");
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      float dt = Math.min(0.1F, Gdx.graphics.getDeltaTime());
      this.animTime += dt;
      float targetRatio = this.loadingDialog.getProgressRatio();
      if (targetRatio <= 0.001F) {
         this.smoothRatio = 0.0F;
      } else {
         this.smoothRatio += (targetRatio - this.smoothRatio) * Math.min(1.0F, dt * 8.0F);
      }

      // Draw native 1009x379 carved parchment frame 1:1 (zero stretch blur)
      super.renderContext.drawTextureSized(this.backgroundTexture, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);

      // True symmetry locked to the top-center carved lotus ornament (1009 / 2 = 504.5)
      float centerX = this.getX() + this.getWidth() * 0.5F;
      String heading = this.loadingDialog.downloading
         ? "ĐANG TẢI TÀI NGUYÊN..."
         : (this.loadingDialog.hasError ? "TẢI DỮ LIỆU GIÁN ĐOẠN" : "CẬP NHẬT TÀI NGUYÊN");
      super.renderContext.drawText(
         FontManager.PLAIN_FONT,
         heading,
         centerX,
         this.getY() + 280.0F,
         Anchor.BOTTOM_CENTER,
         32.0F,
         this.loadingDialog.hasError ? this.errorColor : this.titleColor
      );

      super.renderContext.drawText(
         FontManager.PLAIN_FONT,
         this.loadingDialog.progressText,
         centerX,
         this.getY() + 242.0F,
         Anchor.BOTTOM_CENTER,
         22.0F,
         this.loadingDialog.hasError ? this.errorColor : this.statusColor
      );

      // Authentic HUD-matched progress bar: ui/13 carved bronze-jade frame + ui/6 glossy jade crystal fill
      float barW = 680.0F;
      float barH = 48.0F;
      float barX = centerX - barW * 0.5F;
      float barY = this.getY() + 182.0F;
      super.renderContext.drawNinePatch(this.progressFramePatch, barX, barY, barW, barH, Anchor.BOTTOM_LEFT);

      float padX = 11.0F;
      float padY = 10.0F;
      float innerW = barW - padX * 2.0F;
      float innerH = barH - padY * 2.0F;
      float ratio = Math.max(0.0F, Math.min(1.0F, this.smoothRatio));
      if (ratio > 0.004F) {
         float fillW = Math.max(12.0F, innerW * ratio);
         super.renderContext.drawTextureSized(this.jadeFillTexture, barX + padX, barY + padY, fillW, innerH, Anchor.BOTTOM_LEFT);
         if (this.loadingDialog.downloading && fillW > 48.0F) {
            float sweep = (this.animTime * 0.75F) % 1.0F;
            float shimW = Math.min(96.0F, fillW * 0.40F);
            float shimX = barX + padX + sweep * (fillW - shimW);
            super.renderContext.getShapeDrawer().drawFilledRectangle(shimX, barY + padY + 2.0F, shimW, innerH - 4.0F, this.shimmerTint);
         }
      } else {
         // Subtle jade-tinted recessed sheen while waiting to download
         super.renderContext.setBatchColor(this.idleFillTint);
         super.renderContext.drawTextureSized(this.jadeFillTexture, barX + padX, barY + padY, innerW, innerH, Anchor.BOTTOM_LEFT);
         super.renderContext.resetBatchColor();
      }

      int pct = Math.round(Math.max(0.0F, Math.min(1.0F, targetRatio)) * 100.0F);
      String barLabel;
      if (this.loadingDialog.downloading) {
         barLabel = "Đang tải... " + pct + "%";
      } else if (this.loadingDialog.hasError) {
         barLabel = "Bấm Tải để tiếp tục (" + pct + "%)";
      } else if (Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL) {
         barLabel = "Tải 1 lần - Tự lưu vào trình duyệt";
      } else {
         barLabel = "Sẵn sàng tải gói tài nguyên HD";
      }
      // Use DEFAULT_FONT (baked crisp dark shadow) at >= 21px so letters are razor-sharp on all screens
      super.renderContext.drawText(
         FontManager.DEFAULT_FONT,
         barLabel,
         centerX,
         barY + barH * 0.52F,
         Anchor.CENTER,
         21.0F,
         Color.WHITE
      );

      // Rotating crisp gameplay tip (>= 20px PLAIN_FONT, generously padded above bottom wood border)
      int tipIdx = ((int)(this.animTime / 5.0F)) % GAMEPLAY_TIPS.length;
      float tipPhase = this.animTime % 5.0F;
      float tipAlpha = 0.95F;
      if (tipPhase < 0.35F) {
         tipAlpha = 0.95F * (tipPhase / 0.35F);
      } else if (tipPhase > 4.65F) {
         tipAlpha = 0.95F * Math.max(0.0F, (5.0F - tipPhase) / 0.35F);
      }
      this.tipColor.a = tipAlpha;
      super.renderContext.drawText(
         FontManager.PLAIN_FONT,
         GAMEPLAY_TIPS[tipIdx],
         centerX,
         this.getY() + 62.0F,
         Anchor.BOTTOM_CENTER,
         20.0F,
         this.tipColor
      );

      super.draw(batch, parentAlpha);
   }
}
