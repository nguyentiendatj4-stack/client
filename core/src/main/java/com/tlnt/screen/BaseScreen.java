package com.tlnt.screen;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Box2DDebugRenderer;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.ScreenUtils;
import com.tlnt.core.DebugCursorText;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.camera.PingSender;
import com.tlnt.engine.input.ActorDebugInspector;
import com.tlnt.engine.input.InputHandler;
import com.tlnt.engine.physics.PhysicsWorld;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;

public abstract class BaseScreen extends Scene2dScreen {
   public boolean active;
   public final PhysicsWorld debugScrollPane;
   public final Box2DDebugRenderer box2dDebugRenderer;
   public InputMultiplexer editorViewport;
   private final Vector2 tmpCursorPos = new Vector2();
   private final Color tmpCursorColor = new Color(1.0F, 1.0F, 1.0F, 1.0F);
   private float lastOverlayZoom = Float.NaN;
   private String cachedZoomText = "";
   private int lastOverlayFps = -1;
   private long lastOverlayPing = Long.MIN_VALUE;
   private String cachedFpsPingText = "";
   private String cachedPingShortText = "-- ms";
   private final NinePatchAsset pingPillPatch = NinePatchAsset.obtain("ui/13", 12);
   private final Color sigGoodColor = new Color(0.28F, 0.90F, 0.50F, 0.96F);
   private final Color sigWarnColor = new Color(0.98F, 0.78F, 0.25F, 0.95F);
   private final Color sigBadColor = new Color(0.96F, 0.36F, 0.32F, 0.95F);
   private final Color sigDimColor = new Color(0.85F, 0.80F, 0.72F, 0.22F);
   private final Color pingTextColor = new Color(0.96F, 0.93F, 0.86F, 0.92F);
   private final Color debugTextColor = new Color(0.92F, 0.88F, 0.78F, 0.85F);

   public BaseScreen() {
      this(WorldConfig.GRAVITY);
   }

   public BaseScreen(Vector2 gravity) {
      this.debugScrollPane = new PhysicsWorld(new World(gravity, true));
      this.box2dDebugRenderer = new Box2DDebugRenderer();
      new PingSender(this);
      this.onCreate();
   }

   public abstract void onCreate();

   @Override
   public final void show() {
      InputHandler.getInstance().setRenderContext(super.renderContext);
      if (this.editorViewport == null) {
         this.editorViewport = this.createInputMultiplexer();
      }

      Gdx.input.setInputProcessor(this.editorViewport);
      this.onShow();
   }

   public InputMultiplexer createInputMultiplexer() {
      InputMultiplexer multiplexer;
      (multiplexer = new InputMultiplexer()).addProcessor(new ActorDebugInspector(this.getStage()));
      multiplexer.addProcessor(this.getStage());
      multiplexer.addProcessor(InputHandler.getInstance());
      multiplexer.addProcessor(this);
      return multiplexer;
   }

   public void onShow() {
   }

   @Override
   public final void update(float delta) {
      this.onUpdate(delta);
      this.debugScrollPane.update(delta);
   }

   public abstract void onUpdate(float delta);

   @Override
   public final void renderWorld(RenderContext ctx) {
      ScreenUtils.clear(this.isEditorMode() ? Color.BLACK : GameMain.BG_COLOR);
      if (this.isEditorMode()) {
         this.getEditorViewport().apply();
         ctx.useDebugCamera();
         ctx.restartBatch();
         this.debugScrollPane.renderDebug(ctx);
         this.debugScrollPane.render(ctx);
         ctx.endBatch();
         this.debugScrollPane.processQueues();
         this.box2dDebugRenderer.render(this.debugScrollPane.getBox2dWorld(), this.getEditorCamera().combined);
      } else {
         this.getWorldViewport().apply();
         ctx.useWorldCamera();
         ctx.restartBatch();
         this.debugScrollPane.render(ctx);
         ctx.endBatch();
         this.debugScrollPane.processQueues();
      }
   }

   @Override
   public void renderOverlay(RenderContext ctx, float delta) {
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

      // Clean commercial ping signal pill; verbose FPS/Zoom only shown when enabled in Settings
      boolean isIOS = Gdx.app.getType() == Application.ApplicationType.iOS;
      float infoX = (isIOS ? 76.0F : 12.0F) + com.tlnt.core.HudLayoutConfig.fpsOffsetX(isIOS);
      float infoY = (isIOS ? 18.0F : 10.0F) + com.tlnt.core.HudLayoutConfig.fpsOffsetY(isIOS);
      int fps = Gdx.graphics.getFramesPerSecond();
      long ping = GameState.pingMs;
      if (ping != this.lastOverlayPing) {
         this.cachedPingShortText = ping > 0L ? (ping + " ms") : "...";
      }
      int bars = ping <= 0L ? 1 : (ping < 110L ? 4 : (ping < 180L ? 3 : (ping < 280L ? 2 : 1)));
      Color barColor = ping <= 0L ? this.sigWarnColor : (ping < 110L ? this.sigGoodColor : (ping < 220L ? this.sigWarnColor : this.sigBadColor));

      ShapeDrawer sd = ctx.getShapeDrawer();
      float pillW = Settings.showDebugStats ? 286.0F : 124.0F;
      float pillH = 34.0F;
      ctx.drawNinePatch(this.pingPillPatch, infoX, infoY, pillW, pillH, Anchor.BOTTOM_LEFT);
      for (int b = 0; b < 4; b++) {
         float bx = infoX + 12.0F + b * 6.0F;
         float bh = 6.0F + b * 3.5F;
         sd.drawFilledRectangle(bx, infoY + 8.0F, 4.0F, bh, b < bars ? barColor : this.sigDimColor);
      }

      if (Settings.showDebugStats) {
         float zoom = ctx.getWorldCamera().zoom;
         if (zoom != this.lastOverlayZoom) {
            this.lastOverlayZoom = zoom;
            int z100 = Math.round(zoom * 100.0F);
            this.cachedZoomText = (z100 / 100) + "." + (z100 % 100 < 10 ? "0" : "") + (z100 % 100);
         }
         if (fps != this.lastOverlayFps || ping != this.lastOverlayPing) {
            this.lastOverlayFps = fps;
            this.lastOverlayPing = ping;
            this.cachedFpsPingText = this.cachedPingShortText + " | " + fps + " FPS | x" + this.cachedZoomText;
         }
         ctx.drawText(FontManager.DEFAULT_FONT, this.cachedFpsPingText, infoX + 42.0F, infoY + pillH * 0.52F, Anchor.MIDDLE_LEFT, 18.0F, this.debugTextColor);
      } else {
         this.lastOverlayPing = ping;
         ctx.drawText(FontManager.DEFAULT_FONT, this.cachedPingShortText, infoX + 42.0F, infoY + pillH * 0.52F, Anchor.MIDDLE_LEFT, 18.0F, this.pingTextColor);
      }
      ctx.endBatch();
   }

   public final PhysicsWorld getPhysicsWorld() {
      return this.debugScrollPane;
   }

   @Override
   public final void dispose() {
      this.debugScrollPane.dispose();
      this.box2dDebugRenderer.dispose();
      this.onDispose();
   }

   public abstract void onDispose();
}
