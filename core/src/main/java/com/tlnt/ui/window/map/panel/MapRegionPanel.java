package com.tlnt.ui.window.map.panel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.font.FontFactory;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.worldboss.WorldBossInfo;
import com.tlnt.model.worldmap.WorldMapPage;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.ui.widget.ScrollPaneFactory;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.GamePanel;
import com.tlnt.util.GameUtils;
import com.tlnt.world.entity.decoration.WorldMapEntity;
import com.tlnt.world.entity.player.PlayerEntity;

public final class MapRegionPanel extends GamePanel {
   private static final float CONTENT_W = 1247.0F;
   private static final float CONTENT_H = 610.0F;
   // Exact inset to tuck the map cleanly behind the ui/172 bamboo frame poles (solid edge 21..40px)
   private static final float FRAME_PAD_X = 28.0F;
   private static final float FRAME_PAD_Y = 26.0F;
   private static final float VIEW_W = CONTENT_W - FRAME_PAD_X * 2.0F;
   private static final float MARKER_HIT_SIZE = 32.0F;

   public WorldMapPage mapData;
   public Table markerTable;
   private final ScrollPane scrollPane;
   private final NinePatchAsset borderNinePatch;
   private final Array<MapMarkerButton> markerButtons = new Array<>();
   private final CenterOnMeButton centerMeButton;
   private final float mapScale;
   private final float displayW;
   private final float displayH;
   private float animTime = 0.0F;
   private boolean pendingCenterOnCurrent = true;
   private int lastObservedMapId = Integer.MIN_VALUE;
   private final Vector2 tmpPos = new Vector2();
   private final GlyphLayout labelLayout = new GlyphLayout();

   private static final Color COL_CUR_DOT = new Color(0.18F, 0.88F, 0.50F, 1.0F);
   private static final Color COL_CUR_BG = new Color(0.05F, 0.24F, 0.14F, 0.95F);
   private static final Color COL_CUR_BORDER = new Color(0.45F, 0.96F, 0.68F, 1.0F);
   private static final Color COL_BOSS_DOT = new Color(0.95F, 0.16F, 0.12F, 1.0F);
   private static final Color COL_BOSS_RING = new Color(1.0F, 0.42F, 0.12F, 0.85F);
   private static final Color COL_QUEST_DOT = new Color(1.0F, 0.82F, 0.18F, 1.0F);
   private static final Color COL_QUEST_BG = new Color(0.18F, 0.10F, 0.02F, 0.94F);
   private static final Color COL_TOWER_DOT = new Color(0.92F, 0.68F, 0.14F, 1.0F);
   private static final Color COL_NORMAL_DOT = new Color(0.92F, 0.25F, 0.20F, 0.96F);
   private static final Color COL_HOVER_DOT = new Color(1.0F, 0.72F, 0.16F, 1.0F);
   private static final Color COL_LABEL_BG = new Color(0.07F, 0.05F, 0.03F, 0.86F);
   private static final Color COL_LABEL_BORDER = new Color(0.86F, 0.70F, 0.36F, 0.86F);
   private static final Color COL_TIP_BG = new Color(0.07F, 0.05F, 0.04F, 0.95F);
   private static final Color COL_TIP_BORDER = new Color(0.88F, 0.68F, 0.28F, 0.95F);
   private static final Color COL_LEGEND_BG = new Color(0.10F, 0.07F, 0.04F, 0.90F);
   private static final Color COL_BTN_BG = new Color(0.06F, 0.23F, 0.14F, 0.93F);
   private static final Color COL_BTN_HOVER = new Color(0.10F, 0.36F, 0.22F, 0.97F);
   private static final Color COL_PULSE = new Color();

   public MapRegionPanel(RenderContext ctx, WorldMapPage page) {
      super(ctx);
      this.mapData = page;
      this.borderNinePatch = NinePatchAsset.obtain("ui/172", 90);
      this.markerTable = new Table();
      this.scrollPane = ScrollPaneFactory.createScrollPane(this.markerTable);
      this.scrollPane.setOverscroll(false, false);
      this.add(this.scrollPane).grow().pad(FRAME_PAD_Y, FRAME_PAD_X, FRAME_PAD_Y, FRAME_PAD_X);

      TextureAsset mapTexture = TextureAsset.obtain(this.mapData.mapImagePath);
      float rawW = (mapTexture != null && mapTexture.getWidth() > 1) ? (float)mapTexture.getWidth() : 3000.0F;
      float rawH = (mapTexture != null && mapTexture.getHeight() > 1) ? (float)mapTexture.getHeight() : 2126.0F;
      // Fit full West-to-East continent width cleanly inside the bamboo frame; gentle vertical scroll only
      this.mapScale = rawW > VIEW_W ? (VIEW_W / rawW) : 1.0F;
      this.displayW = rawW * this.mapScale;
      this.displayH = rawH * this.mapScale;
      if (this.displayW <= VIEW_W + 1.0F) {
         this.scrollPane.setScrollingDisabled(true, false);
      }

      MapRegionBackground background = new MapRegionBackground(this, super.renderContext, this.scrollPane).setBackgroundTexture(mapTexture);
      this.markerTable.add(background).size(this.displayW, this.displayH).expand().bottom().left();

      WorldMapPage.MapMarker[] markers = this.mapData.markers;
      int markerCount = markers != null ? markers.length : 0;
      for (int i = 0; i < markerCount; i++) {
         WorldMapPage.MapMarker marker = markers[i];
         MapMarkerButton btn = this.new MapMarkerButton(this.renderContext, marker);
         this.markerButtons.add(btn);
         this.markerTable.addActor(btn);
      }

      this.centerMeButton = this.new CenterOnMeButton(this.renderContext);
      this.addActor(this.centerMeButton);
   }

   public void onWindowOpened() {
      this.pendingCenterOnCurrent = true;
      this.bringCurrentMarkerToFront();
      this.centerOnCurrentMap();
   }

   public static int getLiveMapId() {
      if (GameMain.instance == null || GameMain.instance.getLoginScreen() == null) {
         return -1;
      }
      WorldMapEntity wm = GameMain.instance.getLoginScreen().editorViewport;
      return wm != null ? wm.getId() : -1;
   }

   public static int getLiveZoneIndex() {
      if (GameMain.instance == null || GameMain.instance.getLoginScreen() == null) {
         return 0;
      }
      WorldMapEntity wm = GameMain.instance.getLoginScreen().editorViewport;
      return wm != null ? wm.skeleton : 0;
   }

   public String getLiveMapName() {
      if (GameMain.instance != null && GameMain.instance.getLoginScreen() != null) {
         WorldMapEntity wm = GameMain.instance.getLoginScreen().editorViewport;
         if (wm != null && wm.POOL2 != null && !wm.POOL2.trim().isEmpty()) {
            return wm.POOL2.trim();
         }
      }
      int rawId = getLiveMapId();
      if (this.mapData != null && this.mapData.markers != null) {
         for (int i = 0; i < this.mapData.markers.length; i++) {
            if (this.mapData.markers[i].mapId == rawId) {
               return this.mapData.markers[i].name;
            }
         }
      }
      return rawId > 0 ? ("Bản đồ #" + rawId) : "Linh Giới Lạc Việt";
   }

   public int resolveDisplayMarkerMapId(int rawMapId) {
      if (rawMapId <= 0 || this.mapData == null || this.mapData.markers == null) {
         return rawMapId;
      }
      for (int i = 0; i < this.mapData.markers.length; i++) {
         if (this.mapData.markers[i].mapId == rawMapId) {
            return rawMapId;
         }
      }
      // Sub-maps & dungeons map cleanly onto their overworld region entrance
      if (rawMapId >= 25 && rawMapId <= 30) {
         return 8; // Bí Cảnh Rừng Linh Mộc -> Rừng Thần Mộc
      }
      if (rawMapId >= 31 && rawMapId <= 33) {
         return 14; // Lôi Vực Sấm Sét -> Đỉnh Phong Thạch
      }
      if (rawMapId >= 34 && rawMapId <= 40) {
         return 41; // Tế Đàn Cổ -> Cổ Tháp Lạc Việt
      }
      if (rawMapId == 22) {
         return 2; // Thượng Nguồn Lạc Việt -> Làng Nắng Mai
      }
      return 2;
   }

   private MapMarkerButton findCurrentMarkerButton() {
      int displayMapId = resolveDisplayMarkerMapId(getLiveMapId());
      for (int i = 0; i < this.markerButtons.size; i++) {
         MapMarkerButton btn = this.markerButtons.get(i);
         if (btn.mapMarker.mapId == displayMapId) {
            return btn;
         }
      }
      return null;
   }

   private void bringCurrentMarkerToFront() {
      MapMarkerButton cur = findCurrentMarkerButton();
      if (cur != null) {
         cur.toFront();
      }
   }

   public boolean centerOnCurrentMap() {
      MapMarkerButton cur = findCurrentMarkerButton();
      if (cur == null) {
         return false;
      }
      this.scrollPane.layout();
      float viewW = this.scrollPane.getWidth();
      float viewH = this.scrollPane.getHeight();
      if (viewW <= 1.0F || viewH <= 1.0F) {
         return false;
      }
      float cx = cur.getX() + cur.getWidth() * 0.5F;
      float cy = cur.getY() + cur.getHeight() * 0.5F;
      float maxX = this.scrollPane.getMaxX();
      float maxY = this.scrollPane.getMaxY();

      float targetX = maxX > 0.0F ? Math.max(0.0F, Math.min(maxX, cx - viewW * 0.5F)) : 0.0F;
      // libGDX ScrollPane scrollY=0 is TOP of content, while Actor y=0 is BOTTOM
      float yFromTop = this.displayH - cy;
      float targetY = maxY > 0.0F ? Math.max(0.0F, Math.min(maxY, yFromTop - viewH * 0.5F)) : 0.0F;

      this.scrollPane.setScrollX(targetX);
      this.scrollPane.setScrollY(targetY);
      this.scrollPane.updateVisualScroll();
      return true;
   }

   public static WorldBossInfo findAliveBossForMarker(WorldMapPage.MapMarker marker) {
      if (marker == null || marker.name == null || GameState.worldBosses == null) {
         return null;
      }
      String target = marker.name.trim();
      if (target.isEmpty()) {
         return null;
      }
      for (int i = 0; i < GameState.worldBosses.size; i++) {
         WorldBossInfo boss = GameState.worldBosses.get(i);
         if (boss != null && boss.state == WorldBossInfo.STATE_ALIVE && boss.mapName != null) {
            if (boss.mapName.trim().equalsIgnoreCase(target)) {
               return boss;
            }
         }
      }
      return null;
   }

   public static boolean isQuestTargetMap(int mapId) {
      return GameState.tutorialState != null
         && GameState.tutorialState.questId > 0
         && GameState.tutorialState.targetMapId == mapId;
   }

   private float measureTextWidth(BitmapFont font, String text, float fontSize) {
      if (text == null || text.isEmpty()) {
         return 0.0F;
      }
      FontFactory.scaleAndTintFont(font, fontSize, 1.0F, 1.0F, 1.0F, 1.0F);
      this.labelLayout.setText(font, text);
      return this.labelLayout.width;
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      this.animTime += Gdx.graphics.getDeltaTime();

      int liveMapId = getLiveMapId();
      if (liveMapId != this.lastObservedMapId) {
         this.lastObservedMapId = liveMapId;
         this.pendingCenterOnCurrent = true;
         this.bringCurrentMarkerToFront();
      }
      if (this.pendingCenterOnCurrent && this.centerOnCurrentMap()) {
         this.pendingCenterOnCurrent = false;
      }

      // Position "Về vị trí tôi" quick-center button cleanly inside top-right inner corner
      float btnW = 166.0F;
      float btnH = 32.0F;
      this.centerMeButton.setSize(btnW, btnH);
      this.centerMeButton.setPosition(Math.round(this.getWidth() - 48.0F - btnW), Math.round(this.getHeight() - 46.0F - btnH));

      super.draw(batch, parentAlpha);

      RenderContext ctx = super.renderContext;
      // Draw inner bamboo frame cleanly over ScrollPane edges (zero map bleed!)
      ctx.drawNinePatch(
         this.borderNinePatch,
         this.getX(),
         this.getY(),
         this.getWidth(),
         this.getHeight() + 1.0F,
         Anchor.BOTTOM_LEFT
      );

      // Crisp title centered on top parchment strip
      String title = this.mapData.name;
      float textX = Math.round(this.getX() + this.getWidth() / 2.0F);
      float textY = Math.round(this.getY() + 623.0F);
      ctx.drawTextColorName(FontManager.PLAIN_FONT, title, textX, textY, Anchor.BOTTOM_CENTER, 30.0F, "#8B4E23");

      // Crisp shadowed DEFAULT_FONT for all badges, legend & tooltips (sharp at every viewport scale!)
      BitmapFont crispFont = FontManager.DEFAULT_FONT;

      // Current-location header badge on the parchment strip left of title
      drawCurrentLocationHeader(ctx, crispFont);

      // Legend bar cleanly in the parchment strip BELOW the bamboo frame so it never covers any map markers!
      drawLegendBar(ctx, crispFont);

      // Draw rich hover tooltip above all markers and frame
      MapMarkerButton hovered = null;
      for (int i = 0; i < this.markerButtons.size; i++) {
         MapMarkerButton btn = this.markerButtons.get(i);
         if (btn.isOver()) {
            hovered = btn;
            break;
         }
      }
      if (hovered != null) {
         drawMarkerTooltip(ctx, crispFont, hovered);
      }
   }

   private void drawCurrentLocationHeader(RenderContext ctx, BitmapFont font) {
      ShapeDrawer sd = ctx.getShapeDrawer();
      String liveName = getLiveMapName();
      int zoneIdx = getLiveZoneIndex();
      String label = "Đang ở: " + liveName + " (Khu " + zoneIdx + ")";
      float fontSize = 18.5F;
      float textW = measureTextWidth(font, label, fontSize);
      float pillW = Math.min(448.0F, Math.round(textW + 38.0F));
      float pillH = 31.0F;
      float px = Math.round(this.getX() + 30.0F);
      float py = Math.round(this.getY() + 620.0F);

      sd.drawFilledRectangle(px, py, pillW, pillH, COL_CUR_BG);
      sd.drawRectangle(px, py, pillW, pillH, COL_CUR_BORDER, 1.8F);
      float dotPulse = 5.0F + (float)Math.sin(this.animTime * 5.0F) * 1.1F;
      sd.drawFilledCircle(px + 14.0F, py + pillH * 0.5F, dotPulse, COL_CUR_DOT);
      ctx.drawTextColorName(font, label, Math.round(px + 26.0F), Math.round(py + pillH * 0.5F + 1.0F), Anchor.MIDDLE_LEFT, fontSize, "#B4FFD4");
      sd.setColor(Color.WHITE);
   }

   private void drawLegendBar(RenderContext ctx, BitmapFont font) {
      ShapeDrawer sd = ctx.getShapeDrawer();
      float fontSize = 16.0F;
      String tCur = "Vị trí của bạn";
      String tBoss = "Boss đang sống";
      String tQuest = "Nhiệm vụ";
      String tWarp = "Nhấn điểm để dịch chuyển (kéo lên/xuống)";

      float wCur = measureTextWidth(font, tCur, fontSize);
      float wBoss = measureTextWidth(font, tBoss, fontSize);
      float wQuest = measureTextWidth(font, tQuest, fontSize);
      float wWarp = measureTextWidth(font, tWarp, fontSize);

      float gap = 26.0F;
      float contentW = (14.0F + wCur) + gap + (14.0F + wBoss) + gap + (16.0F + wQuest) + gap + (14.0F + wWarp);
      float barW = Math.min(this.getWidth() - 40.0F, Math.round(contentW + 36.0F));
      float barH = 31.0F;
      float bx = Math.round(this.getX() + (this.getWidth() - barW) * 0.5F);
      // Placed cleanly in the parchment margin below the bottom bamboo rail (y = -34) -> 0% overlap with map!
      float by = Math.round(this.getY() - 34.0F);

      sd.drawFilledRectangle(bx, by, barW, barH, COL_LEGEND_BG);
      sd.drawRectangle(bx, by, barW, barH, COL_TIP_BORDER, 1.6F);

      float cy = Math.round(by + barH * 0.5F);
      float x = bx + 20.0F;

      // Current location dot
      sd.drawFilledCircle(x, cy, 5.5F, COL_CUR_DOT);
      sd.setColor(Color.GOLD);
      sd.drawCircle(x, cy, 7.8F, 1.5F);
      ctx.drawTextColorName(font, tCur, Math.round(x + 14.0F), cy + 1.0F, Anchor.MIDDLE_LEFT, fontSize, "#8BFFBC");

      // Boss dot
      x += 14.0F + wCur + gap;
      sd.drawFilledCircle(x, cy, 5.5F, COL_BOSS_DOT);
      sd.setColor(Color.GOLD);
      sd.drawCircle(x, cy, 7.8F, 1.5F);
      ctx.drawTextColorName(font, tBoss, Math.round(x + 14.0F), cy + 1.0F, Anchor.MIDDLE_LEFT, fontSize, "#FF9482");

      // Quest badge
      x += 14.0F + wBoss + gap;
      sd.drawFilledCircle(x, cy, 7.5F, COL_QUEST_DOT);
      ctx.drawTextColorName(FontManager.PLAIN_FONT, "!", x, cy, Anchor.CENTER, 14.0F, "#2E1600");
      ctx.drawTextColorName(font, tQuest, Math.round(x + 16.0F), cy + 1.0F, Anchor.MIDDLE_LEFT, fontSize, "#FFE875");

      // Fast warp hint
      x += 16.0F + wQuest + gap;
      sd.drawFilledCircle(x, cy, 5.5F, COL_NORMAL_DOT);
      ctx.drawTextColorName(font, tWarp, Math.round(x + 14.0F), cy + 1.0F, Anchor.MIDDLE_LEFT, fontSize, "#FAF4E4");
      sd.setColor(Color.WHITE);
   }

   private void drawMarkerTooltip(RenderContext ctx, BitmapFont font, MapMarkerButton btn) {
      WorldMapPage.MapMarker marker = btn.mapMarker;
      WorldBossInfo aliveBoss = findAliveBossForMarker(marker);
      boolean questTarget = isQuestTargetMap(marker.mapId);
      int rawMapId = getLiveMapId();
      int displayMapId = resolveDisplayMarkerMapId(rawMapId);
      boolean isExactCurrent = marker.mapId == rawMapId;
      boolean isMappedCurrent = marker.mapId == displayMapId;
      boolean isSubMap = isMappedCurrent && !isExactCurrent;

      // Convert button stage coordinates cleanly into MapRegionPanel parent space
      this.tmpPos.set(btn.getWidth() * 0.5F, btn.getHeight() + 8.0F);
      btn.localToStageCoordinates(this.tmpPos);
      if (this.getParent() != null) {
         this.getParent().stageToLocalCoordinates(this.tmpPos);
      }

      String bossText = aliveBoss != null ? ("BOSS: " + aliveBoss.name + " (Lv." + aliveBoss.level + ")") : null;
      String questText = questTarget ? "[!] Nhiệm vụ chính tuyến tại đây" : null;
      String footer;
      String footerColor;
      if (isExactCurrent) {
         footer = "Vị trí hiện tại của bạn";
         footerColor = "#8BFFBC";
      } else if (isSubMap) {
         footer = "Đang ở phó bản: " + getLiveMapName() + " (Nhấn để về đây)";
         footerColor = "#A8FFD0";
      } else if (marker.mapId == 41) {
         footer = "[Nhấn để mở Cổ Tháp 50 Tầng]";
         footerColor = "#FFE075";
      } else {
         footer = "[Nhấn để dịch chuyển nhanh]";
         footerColor = "#F2ECD8";
      }

      float maxW = Math.max(measureTextWidth(font, marker.name, 19.5F), measureTextWidth(font, footer, 16.0F));
      if (bossText != null) maxW = Math.max(maxW, measureTextWidth(font, bossText, 16.5F));
      if (questText != null) maxW = Math.max(maxW, measureTextWidth(font, questText, 16.5F));

      int extraLines = 1 + (aliveBoss != null ? 1 : 0) + (questTarget ? 1 : 0);
      float boxW = Math.max(260.0F, Math.round(maxW + 36.0F));
      float boxH = 40.0F + extraLines * 23.0F;

      float px = Math.round(this.tmpPos.x - boxW * 0.5F);
      float py = Math.round(this.tmpPos.y + 10.0F);
      float minX = this.getX() + 44.0F;
      float maxX = this.getX() + this.getWidth() - boxW - 44.0F;
      float minY = this.getY() + 46.0F;
      float maxY = this.getY() + this.getHeight() - boxH - 46.0F;
      if (px < minX) px = minX;
      if (px > maxX) px = maxX;
      if (py > maxY) py = Math.round(this.tmpPos.y - boxH - 38.0F);
      if (py < minY) py = minY;

      ShapeDrawer sd = ctx.getShapeDrawer();
      sd.drawFilledRectangle(px, py, boxW, boxH, COL_TIP_BG);
      Color borderCol = isMappedCurrent ? COL_CUR_BORDER : (aliveBoss != null ? COL_BOSS_RING : COL_TIP_BORDER);
      sd.drawRectangle(px, py, boxW, boxH, borderCol, 2.0F);

      float cx = Math.round(px + boxW * 0.5F);
      float lineY = Math.round(py + boxH - 19.0F);
      ctx.drawTextColorName(font, marker.name, cx, lineY, Anchor.CENTER, 19.5F, isMappedCurrent ? "#9EFFC8" : "#FFE078");
      lineY -= 24.0F;

      if (bossText != null) {
         ctx.drawTextColorName(font, bossText, cx, lineY, Anchor.CENTER, 16.5F, "#FF8575");
         lineY -= 23.0F;
      }
      if (questText != null) {
         ctx.drawTextColorName(font, questText, cx, lineY, Anchor.CENTER, 16.5F, "#FFEC7A");
         lineY -= 23.0F;
      }
      ctx.drawTextColorName(font, footer, cx, lineY, Anchor.CENTER, 16.0F, footerColor);
      sd.setColor(Color.WHITE);
   }

   private class CenterOnMeButton extends ShapeButton {
      public CenterOnMeButton(RenderContext ctx) {
         super(ctx);
         this.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               MapRegionPanel.this.bringCurrentMarkerToFront();
               MapRegionPanel.this.centerOnCurrentMap();
            }
         });
      }

      @Override
      public final void drawBackground() {
         ShapeDrawer sd = super.renderContext.getShapeDrawer();
         float bx = Math.round(this.getX());
         float by = Math.round(this.getY());
         float bw = this.getWidth();
         float bh = this.getHeight();
         sd.drawFilledRectangle(bx, by, bw, bh, this.isOver() ? COL_BTN_HOVER : COL_BTN_BG);
         sd.drawRectangle(bx, by, bw, bh, COL_CUR_BORDER, 1.8F);

         // Mini target crosshair icon on the left
         float ix = bx + 17.0F;
         float iy = by + bh * 0.5F;
         sd.setColor(COL_CUR_BORDER);
         sd.drawCircle(ix, iy, 6.5F, 1.6F);
         sd.drawFilledCircle(ix, iy, 2.8F, Color.GOLD);
         super.renderContext.drawTextColorName(
            FontManager.DEFAULT_FONT, "Về vị trí tôi", Math.round(bx + 30.0F), Math.round(iy + 1.0F), Anchor.MIDDLE_LEFT, 16.5F, "#CEFFE4"
         );
         sd.setColor(Color.WHITE);
      }
   }

   public class MapMarkerButton extends ShapeButton {

      public final MapRegionPanel outerPanel = MapRegionPanel.this;
      public WorldMapPage.MapMarker mapMarker;

      public MapMarkerButton(RenderContext ctx, WorldMapPage.MapMarker marker) {
         super(ctx);
         this.mapMarker = marker;
         float scaledX = Math.round(this.mapMarker.x * MapRegionPanel.this.mapScale);
         float scaledY = Math.round(this.mapMarker.y * MapRegionPanel.this.mapScale);
         this.setSize(MARKER_HIT_SIZE, MARKER_HIT_SIZE);
         this.setPosition(scaledX - MARKER_HIT_SIZE * 0.5F, scaledY - MARKER_HIT_SIZE * 0.5F);
         this.addListener(new MapMarkerClickListener(this, MapRegionPanel.this));
      }

      @Override
      public final void drawBackground() {
         ShapeDrawer shapeDrawer = super.renderContext.getShapeDrawer();
         float centerX = Math.round(this.getX() + this.getWidth() / 2.0F);
         float centerY = Math.round(this.getY() + this.getHeight() / 2.0F);
         int rawMapId = getLiveMapId();
         int displayMapId = MapRegionPanel.this.resolveDisplayMarkerMapId(rawMapId);
         boolean isCurrent = this.mapMarker.mapId == displayMapId;
         WorldBossInfo aliveBoss = findAliveBossForMarker(this.mapMarker);
         boolean questTarget = isQuestTargetMap(this.mapMarker.mapId);
         float t = MapRegionPanel.this.animTime;

         // Pulsing emerald-gold beacon underneath the player's current location
         if (isCurrent) {
            float wave1 = (t * 0.95F) % 1.0F;
            COL_PULSE.set(0.22F, 0.96F, 0.58F, (1.0F - wave1) * 0.90F);
            shapeDrawer.setColor(COL_PULSE);
            shapeDrawer.drawCircle(centerX, centerY, 17.0F + wave1 * 24.0F, 2.8F);

            float wave2 = ((t * 0.95F) + 0.5F) % 1.0F;
            COL_PULSE.set(1.0F, 0.88F, 0.34F, (1.0F - wave2) * 0.72F);
            shapeDrawer.setColor(COL_PULSE);
            shapeDrawer.drawCircle(centerX, centerY, 17.0F + wave2 * 24.0F, 2.0F);
         }

         // Pulsing World Boss radar halo underneath dot
         if (aliveBoss != null) {
            float wave = (t * 1.15F) % 1.0F;
            float pulseR = (isCurrent ? 20.0F : 11.0F) + wave * 20.0F;
            COL_PULSE.set(1.0F, 0.25F, 0.10F, (1.0F - wave) * 0.85F);
            shapeDrawer.setColor(COL_PULSE);
            shapeDrawer.drawCircle(centerX, centerY, pulseR, 2.4F);

            float wave2 = ((t * 1.15F) + 0.5F) % 1.0F;
            COL_PULSE.set(1.0F, 0.72F, 0.15F, (1.0F - wave2) * 0.65F);
            shapeDrawer.setColor(COL_PULSE);
            shapeDrawer.drawCircle(centerX, centerY, (isCurrent ? 20.0F : 11.0F) + wave2 * 20.0F, 1.8F);
         }

         if (isCurrent) {
            // High-contrast dark emerald backing so player avatar pops sharply on any terrain
            shapeDrawer.drawFilledCircle(centerX, centerY, 19.5F, COL_CUR_BG);
            TextureAsset avatarTex = null;
            PlayerEntity player = PlayerEntity.getInstance();
            if (player != null && player.POOL2 != null && player.POOL2.avatarTexture != null && !player.POOL2.avatarTexture.isEmpty()) {
               avatarTex = TextureAsset.obtain(player.POOL2.avatarTexture);
            }
            if (avatarTex != null && avatarTex.getRegion() != null) {
               float avatarSize = GameUtils.oscillate(0.5F, 31.0F, 35.0F);
               super.renderContext.drawTextureSized(avatarTex, centerX, centerY, avatarSize, avatarSize, Anchor.CENTER);
            } else {
               shapeDrawer.drawFilledCircle(centerX, centerY, 12.0F, COL_CUR_DOT);
               shapeDrawer.drawFilledCircle(centerX, centerY, 5.0F, Color.WHITE);
            }
            float ringR = GameUtils.oscillate(0.5F, 18.0F, 20.5F);
            shapeDrawer.setColor(COL_CUR_BORDER);
            shapeDrawer.drawCircle(centerX, centerY, ringR + 1.8F, 2.6F);
            shapeDrawer.setColor(Color.GOLD);
            shapeDrawer.drawCircle(centerX, centerY, ringR, 1.8F);
         } else {
            boolean isTower = this.mapMarker.mapId == 41;
            float radius = this.isOver() ? 11.5F : (aliveBoss != null ? 9.5F : (isTower ? 9.0F : 7.5F));
            Color fill = this.isOver() ? COL_HOVER_DOT : (aliveBoss != null ? COL_BOSS_DOT : (isTower ? COL_TOWER_DOT : COL_NORMAL_DOT));
            shapeDrawer.drawFilledCircle(centerX, centerY, radius, fill);
            shapeDrawer.setColor((aliveBoss != null || isTower) ? Color.GOLD : Color.WHITE);
            shapeDrawer.drawCircle(centerX, centerY, radius, 2.0F);
         }

         // Razor-sharp shadowed name pill (DEFAULT_FONT 14.5F/16F, integer-snapped -> zero blur!)
         BitmapFont crispFont = FontManager.DEFAULT_FONT;
         if (this.mapMarker.name != null && !this.mapMarker.name.isEmpty()) {
            float labelFontSize = isCurrent ? 16.0F : 14.5F;
            float textW = MapRegionPanel.this.measureTextWidth(crispFont, this.mapMarker.name, labelFontSize);
            float pillW = Math.round(textW + 14.0F);
            float pillH = isCurrent ? 23.0F : 21.0F;
            float pillX = Math.round(centerX - pillW * 0.5F);
            float minPillX = 4.0F;
            float maxPillX = Math.round(MapRegionPanel.this.displayW - pillW - 4.0F);
            if (pillX < minPillX) pillX = minPillX;
            if (pillX > maxPillX) pillX = maxPillX;

            // Place M17 (Đỉnh Linh Băng) pill above its peak when not current so it never crowds M16
            boolean placeAbove = (this.mapMarker.mapId == 17 && !isCurrent && aliveBoss == null);
            float pillY = placeAbove
               ? Math.round(centerY + 13.0F)
               : Math.round(centerY - (isCurrent ? 24.0F : 12.0F) - pillH);
            if (pillY < 4.0F) {
               pillY = Math.round(centerY + (isCurrent ? 24.0F : 12.0F));
            }
            if (pillY + pillH > MapRegionPanel.this.displayH - 4.0F) {
               pillY = Math.round(centerY - (isCurrent ? 24.0F : 12.0F) - pillH);
            }
            shapeDrawer.drawFilledRectangle(pillX, pillY, pillW, pillH, isCurrent ? COL_CUR_BG : COL_LABEL_BG);
            shapeDrawer.drawRectangle(pillX, pillY, pillW, pillH, isCurrent ? COL_CUR_BORDER : COL_LABEL_BORDER, isCurrent ? 1.6F : 1.2F);
            super.renderContext.drawTextColorName(
               crispFont,
               this.mapMarker.name,
               Math.round(pillX + pillW * 0.5F),
               Math.round(pillY + pillH * 0.5F + 1.0F),
               Anchor.CENTER,
               labelFontSize,
               isCurrent ? "#A8FFD0" : "#FFF8E6"
            );
         }

         // Floating crisp "BẠN Ở ĐÂY" pill above current player pin
         float nextTopY = centerY + (isCurrent ? 24.0F : 13.0F);
         if (isCurrent) {
            float bob = (float)Math.sin(t * 4.2F) * 2.0F;
            float pillW = 96.0F;
            float pillH = 20.0F;
            float pillX = Math.round(Math.max(4.0F, Math.min(MapRegionPanel.this.displayW - pillW - 4.0F, centerX - pillW * 0.5F)));
            float pillY = Math.round(nextTopY + bob);
            if (pillY + pillH > MapRegionPanel.this.displayH - 4.0F) {
               pillY = Math.round(centerY - 24.0F - 24.0F - pillH - 2.0F);
            }
            shapeDrawer.drawFilledRectangle(pillX, pillY, pillW, pillH, COL_CUR_BG);
            shapeDrawer.drawRectangle(pillX, pillY, pillW, pillH, Color.GOLD, 1.6F);
            super.renderContext.drawTextColorName(
               crispFont, "BẠN Ở ĐÂY", Math.round(pillX + pillW * 0.5F), Math.round(pillY + pillH * 0.5F + 1.0F), Anchor.CENTER, 14.5F, "#A8FFD0"
            );
            nextTopY = pillY + pillH + 3.0F;
         }

         // Compact crimson "BOSS" pill tag above live World Boss map (stacks cleanly above "BẠN Ở ĐÂY")
         if (aliveBoss != null) {
            float bob = (float)Math.sin(t * 4.5F) * 2.0F;
            float pillW = 54.0F;
            float pillH = 19.0F;
            float pillX = Math.round(centerX - pillW * 0.5F);
            float pillY = Math.round(nextTopY + (isCurrent ? 0.0F : bob));
            shapeDrawer.drawFilledRectangle(pillX, pillY, pillW, pillH, COL_BOSS_DOT);
            shapeDrawer.drawRectangle(pillX, pillY, pillW, pillH, Color.GOLD, 1.5F);
            super.renderContext.drawTextColorName(
               crispFont, "BOSS", Math.round(centerX), Math.round(pillY + pillH * 0.5F + 1.0F), Anchor.CENTER, 14.5F, "#FFF8D4"
            );
         } else if (this.mapMarker.mapId == 41 && !isCurrent) {
            // Golden Cultivation Tower badge on World Map
            float bob = (float)Math.sin(t * 3.8F) * 2.0F;
            float pillW = 56.0F;
            float pillH = 19.0F;
            float pillX = Math.round(centerX - pillW * 0.5F);
            float pillY = Math.round(nextTopY + bob);
            shapeDrawer.drawFilledRectangle(pillX, pillY, pillW, pillH, COL_QUEST_BG);
            shapeDrawer.drawRectangle(pillX, pillY, pillW, pillH, Color.GOLD, 1.6F);
            super.renderContext.drawTextColorName(
               crispFont, "THÁP", Math.round(centerX), Math.round(pillY + pillH * 0.5F + 1.0F), Anchor.CENTER, 14.5F, "#FFE478"
            );
         }

         // Bouncing golden "!" quest indicator badge
         if (questTarget) {
            float bob = Math.abs((float)Math.sin(t * 5.2F)) * 5.0F;
            float qx = Math.round(centerX + (isCurrent ? 20.0F : 11.0F));
            float qy = Math.round(centerY + (isCurrent ? 14.0F : 8.0F) + bob);
            shapeDrawer.drawFilledCircle(qx, qy, 9.0F, COL_QUEST_DOT);
            shapeDrawer.setColor(COL_QUEST_BG);
            shapeDrawer.drawCircle(qx, qy, 9.0F, 1.6F);
            super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "!", qx, qy, Anchor.CENTER, 15.0F, "#2E1600");
         }

         shapeDrawer.setColor(Color.WHITE);
      }
   }
}
