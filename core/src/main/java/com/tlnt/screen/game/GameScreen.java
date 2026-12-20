package com.tlnt.screen.game;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.tlnt.core.ClientConfig;
import com.tlnt.core.DebugCursorText;
import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.screen.BaseScreen;
import com.tlnt.screen.game.dialog.LoginDialogManager;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.util.GameUtils;

public final class GameScreen extends BaseScreen {
   public LoginDialogManager active;
   private final Vector2 tmpCursorPos = new Vector2();
   private final Color tmpCursorColor = new Color(1.0F, 1.0F, 1.0F, 1.0F);
   private float lastOverlayZoom = Float.NaN;
   private String cachedZoomText = "";
   private int lastOverlayFps = -1;
   private long lastOverlayPing = Long.MIN_VALUE;
   private String cachedFpsPingText = "";
   private final Color pillBgColor = new Color(0.09F, 0.06F, 0.03F, 0.72F);
   private final Color pillBorderColor = new Color(0.84F, 0.67F, 0.34F, 0.58F);
   private final NinePatchAsset statusPillPatch = NinePatchAsset.obtain("ui/13", 14);
   private final Color statusOkColor = new Color(0.26F, 0.92F, 0.52F, 1.0F);
   private final Color statusWaitColor = new Color(0.98F, 0.80F, 0.28F, 1.0F);
   private final Color statusOffColor = new Color(0.95F, 0.38F, 0.32F, 1.0F);
   private final Color statusTextColor = new Color(1.0F, 0.97F, 0.90F, 1.0F);
   private final Color versionTextColor = new Color(0.98F, 0.94F, 0.84F, 0.85F);
   private final Color dotScratch = new Color(1.0F, 1.0F, 1.0F, 1.0F);

   @Override
   public final void onShow() {
      AudioManager.playMusic("sound_1");
   }

   @Override
   public final void onCreate() {
      this.active = new LoginDialogManager(this);
   }

   @Override
   public final void onUpdate(float delta) {
   }

   @Override
   public final void renderOverlay(RenderContext ctx, float delta) {
      ctx.beginHudBatch();
      if (!DebugCursorText.text.isEmpty()) {
         Vector2 cursorPos = this.getStage().screenToStageCoordinates(this.tmpCursorPos.set((float)Gdx.input.getX(), (float)Gdx.input.getY()));
         float phase = (float)(System.currentTimeMillis() % 3000L) / 3000.0F;
         float red = 0.5F + 0.5F * MathUtils.sin((float) (Math.PI * 2) * phase);
         float green = 0.5F + 0.5F * MathUtils.sin((float) (Math.PI * 2) * phase + (float) (Math.PI * 2.0 / 3.0));
         float blue = 0.5F + 0.5F * MathUtils.sin((float) (Math.PI * 2) * phase + (float) (Math.PI * 4.0 / 3.0));
         this.tmpCursorColor.set(red, green, blue, 1.0F);
         ctx.drawText(FontManager.DEFAULT_FONT, DebugCursorText.text, cursorPos.x, cursorPos.y + 20.0F, Anchor.CENTER, 30.0F, this.tmpCursorColor);
      }

      boolean isIOS = Gdx.app.getType() == Application.ApplicationType.iOS;
      if (Settings.showDebugStats) {
         float infoX = (isIOS ? 76.0F : 12.0F) + com.tlnt.core.HudLayoutConfig.fpsOffsetX(isIOS);
         float infoY = (isIOS ? 18.0F : 10.0F) + com.tlnt.core.HudLayoutConfig.fpsOffsetY(isIOS);
         int fps = Gdx.graphics.getFramesPerSecond();
         long ping = GameState.pingMs;
         if (fps != this.lastOverlayFps || ping != this.lastOverlayPing) {
            this.lastOverlayFps = fps;
            this.lastOverlayPing = ping;
            this.cachedFpsPingText = "FPS: " + fps + " • Ping: " + (ping > 0L ? (ping + " ms") : "...");
         }
         ShapeDrawer dbgSd = ctx.getShapeDrawer();
         dbgSd.drawFilledRectangle(infoX, infoY, 210.0F, 26.0F, this.pillBgColor);
         dbgSd.drawRectangle(infoX, infoY, 210.0F, 26.0F, this.pillBorderColor, 1.2F);
         ctx.drawText(FontManager.PLAIN_FONT, this.cachedFpsPingText, infoX + 10.0F, infoY + 13.5F, Anchor.MIDDLE_LEFT, 15.0F, this.statusTextColor);
      }

      // HUD-matched bronze-jade Server Status Pill (top-right) using authentic ui/13 NinePatch + crisp DEFAULT_FONT
      boolean isOnline = ServerPacketSender.INSTANCE != null && ServerPacketSender.INSTANCE.isConnected();
      boolean isConnecting = !isOnline && ServerPacketSender.INSTANCE != null && ServerPacketSender.INSTANCE.isConnecting();
      Color baseDot = isOnline ? this.statusOkColor : (isConnecting ? this.statusWaitColor : this.statusOffColor);
      float pulseAlpha = isConnecting ? GameUtils.oscillate(0.18F, 0.35F, 1.0F) : 1.0F;
      this.dotScratch.set(baseDot.r, baseDot.g, baseDot.b, pulseAlpha);
      long livePing = GameState.pingMs;
      String statusLabel;
      if (isOnline) {
         statusLabel = livePing > 0L ? ("Trực tuyến  |  " + livePing + " ms") : "Trực tuyến";
      } else if (isConnecting) {
         statusLabel = "Đang kết nối...";
      } else {
         statusLabel = "Chưa kết nối";
      }

      float pillW = isOnline && livePing > 0L ? 270.0F : 200.0F;
      float pillH = 44.0F;
      float pillX = (float)WorldConfig.VIEWPORT_WIDTH - pillW - (isIOS ? 40.0F : 18.0F);
      float pillY = (float)WorldConfig.VIEWPORT_HEIGHT - pillH - (isIOS ? 26.0F : 16.0F);
      ctx.drawNinePatch(this.statusPillPatch, pillX, pillY, pillW, pillH, Anchor.BOTTOM_LEFT);
      ShapeDrawer shapeDrawer = ctx.getShapeDrawer();
      shapeDrawer.drawFilledCircle(pillX + 24.0F, pillY + pillH * 0.5F, 6.0F, this.dotScratch);
      ctx.drawText(FontManager.DEFAULT_FONT, statusLabel, pillX + 40.0F, pillY + pillH * 0.52F, Anchor.MIDDLE_LEFT, 20.0F, this.statusTextColor);

      // Crisp client version watermark at bottom-left (clear of bottom-right web toolbar)
      ctx.drawText(
         FontManager.DEFAULT_FONT,
         "v" + ClientConfig.VERSION,
         isIOS ? 42.0F : 18.0F,
         Settings.showDebugStats ? (isIOS ? 54.0F : 46.0F) : (isIOS ? 22.0F : 14.0F),
         Anchor.BOTTOM_LEFT,
         18.0F,
         this.versionTextColor
      );
      ctx.endBatch();
   }

   @Override
   public final void resize(int width, int height) {
      super.resize(width, height);
      if (this.active != null) {
         if (this.active.POOL != null) {
            this.active.POOL.repositionForViewport();
         }
         if (this.active.POOL2 != null) {
            this.active.POOL2.repositionForViewport();
         }
      }
   }

   @Override
   public final void onDispose() {
   }

   @Override
   public final float computeWorldZoom(int width, int height) {
      if (width > 0 && height > 0) {
         float zoomX = 1920.0F / (float)width;
         float zoomY = 1080.0F / (float)height;
         return Math.max(zoomX, zoomY);
      } else {
         return 1.0F;
      }
   }

}
