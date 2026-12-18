package com.tlnt.ui.window.action;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.tlnt.core.GameMain;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.CompositeSprite;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.worldmap.RegionInfo;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.ui.widget.BaseTable;
import com.tlnt.ui.widget.ScrollPaneFactory;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.WindowType;
import com.tlnt.world.entity.decoration.WorldMapEntity;

public class RegionInfoPopup extends TitledPopup {
   private static final Color COL_SEAL_NORMAL = new Color(0.14F, 0.08F, 0.04F, 0.96F);
   private static final Color COL_SEAL_CURRENT = new Color(0.06F, 0.28F, 0.16F, 0.97F);
   private static final Color COL_RIM_GOLD = new Color(0.92F, 0.74F, 0.34F, 1.0F);
   private static final Color COL_RIM_CURRENT = new Color(0.45F, 0.98F, 0.68F, 1.0F);

   public final Pool<RegionInfoPopup.RegionEntryButton> OVERLAY_COLOR = new RegionButtonPool(this);
   public RegionInfoPopup.RegionListPanel optionsTable;

   public RegionInfoPopup(RenderContext renderContext) {
      super(renderContext, WindowType.ZONE_POPUP, "Khu vực");
      this.addActor(this.optionsTable = new RegionInfoPopup.RegionListPanel(super.renderContext));
   }

   private static int getCurrentZoneId() {
      if (GameMain.instance == null || GameMain.instance.getLoginScreen() == null) {
         return -1;
      }
      WorldMapEntity wm = GameMain.instance.getLoginScreen().editorViewport;
      return wm != null ? wm.skeleton : -1;
   }

   @Override
   public final void drawBackground() {
      super.drawBackground();
      int curZone = getCurrentZoneId();
      super.renderContext
         .drawTextColorName(
            FontManager.PLAIN_FONT,
            "Khu vực hiện tại: " + (curZone >= 0 ? curZone : 0),
            this.getX() + 683.0F,
            this.getY() + 545.0F,
            Anchor.BOTTOM_LEFT,
            24.0F,
            "#8B4E23"
         );
   }

   public final void updateRegionList(RegionInfo[] regions) {
      this.optionsTable.populateRegionEntries(regions);
   }

   public class RegionEntryButton extends ShapeButton {
      public CompositeSprite bgSprite;
      public RegionInfo regionData;

      public RegionEntryButton(RenderContext renderContext) {
         super(renderContext);
         String leftPath = "ui/51";
         String middlePath = "ui/52";
         String rightPath = "ui/53";
         this.bgSprite = CompositeSprite.obtain(leftPath, middlePath, rightPath, false);
         this.addListener(new RegionButtonClickListener(this, RegionInfoPopup.this));
      }

      public final RegionInfoPopup.RegionEntryButton bindRegionData(RegionInfo regionInfo) {
         this.regionData = regionInfo;
         return this;
      }

      @Override
      public final void draw(Batch batch, float parentAlpha) {
         if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.GRAY);
         }

         float x = this.getX();
         float y = this.getY();
         super.renderContext.drawCompositeSprite(this.bgSprite, x, y, this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
         if (this.regionData != null) {
            RegionType[] types = RegionInfoPopup.RegionType.values();
            int loadIdx = Math.max(0, Math.min(types.length - 1, this.regionData.loadLevel));
            RegionType regionType = types[loadIdx];
            boolean isCurrent = this.regionData.regionId == getCurrentZoneId();

            // Outer ornate octagonal frame (84x84)
            super.renderContext.drawTexture(regionType.icon, x + 10.0F, y + 8.0F, Anchor.BOTTOM_LEFT);

            // Clean high-contrast circular lacquer seal behind the zone number so digits pop unmistakably
            float sealX = x + 52.0F;
            float sealY = y + 50.0F;
            ShapeDrawer sd = super.renderContext.getShapeDrawer();
            sd.drawFilledCircle(sealX, sealY, 27.0F, isCurrent ? COL_SEAL_CURRENT : COL_SEAL_NORMAL);
            sd.setColor(isCurrent ? COL_RIM_CURRENT : COL_RIM_GOLD);
            sd.drawCircle(sealX, sealY, 27.0F, 2.2F);
            sd.setColor(Color.WHITE);

            // Big crisp shadowed zone number inside the seal
            String numColor = isCurrent ? "#9EFFC8" : regionType.numberColor;
            super.renderContext
               .drawTextColorName(
                  FontManager.DEFAULT_FONT,
                  String.valueOf(this.regionData.regionId),
                  Math.round(sealX),
                  Math.round(sealY + 1.0F),
                  Anchor.CENTER,
                  34.0F,
                  numColor
               );

            // Right text column: explicit "Khu X" title + population + party count
            float textX = Math.round(x + 106.0F);
            String zoneTitle = isCurrent
               ? ("Khu " + this.regionData.regionId + " (Đang ở)")
               : ("Khu " + this.regionData.regionId);
            super.renderContext
               .drawTextColorName(
                  FontManager.DEFAULT_FONT,
                  zoneTitle,
                  textX,
                  Math.round(y + 66.0F),
                  Anchor.BOTTOM_LEFT,
                  21.0F,
                  isCurrent ? "#8EFFB8" : "#FFE47A"
               );
            String popColor = loadIdx >= 2 ? "#FF8A7A" : (loadIdx == 1 ? "#FFD078" : "#FFFFFF");
            super.renderContext
               .drawTextColorName(
                  FontManager.DEFAULT_FONT,
                  "Dân số: " + this.regionData.playerCount + "/" + this.regionData.maxPlayers,
                  textX,
                  Math.round(y + 41.0F),
                  Anchor.BOTTOM_LEFT,
                  18.5F,
                  popColor
               );
            super.renderContext
               .drawTextColorName(
                  FontManager.DEFAULT_FONT,
                  "Tổ đội: " + this.regionData.partyCount,
                  textX,
                  Math.round(y + 18.0F),
                  Anchor.BOTTOM_LEFT,
                  18.5F,
                  "#F2EAD6"
               );
         }

         super.renderContext.resetBatchColor();
      }
   }

   public class RegionListPanel extends BaseTable {
      public Table contentTable;

      public RegionListPanel(RenderContext renderContext) {
         super(renderContext);
         this.setSize(710.0F, 390.0F);
         this.setPosition(185.0F, 140.0F);
         this.add(ScrollPaneFactory.createScrollPane(this.contentTable = new Table().top().left())).grow();
      }

      public final void populateRegionEntries(RegionInfo[] regions) {
         Array.ArrayIterator iter = this.contentTable.getChildren().iterator();

         while (iter.hasNext()) {
            Actor child;
            if ((child = (Actor)iter.next()) instanceof RegionInfoPopup.RegionEntryButton) {
               RegionInfoPopup.this.OVERLAY_COLOR.free((RegionInfoPopup.RegionEntryButton)child);
            }
         }

         this.contentTable.clear();
         RegionInfo[] regionArray = regions;
         int count = regions.length;

         for (int i = 0; i < count; i++) {
            RegionInfo region = regionArray[i];
            this.contentTable
               .add(RegionInfoPopup.this.OVERLAY_COLOR.obtain().bindRegionData(region))
               .size(345.0F, 100.0F)
               .spaceLeft(20.0F)
               .spaceRight(20.0F)
               .spaceTop(10.0F)
               .spaceBottom(10.0F);
            if (this.contentTable.getChildren().size % 2 == 0) {
               this.contentTable.row();
            }
         }
      }
   }

   public static enum RegionType {
      NORMAL(TextureAsset.obtain("ui/48"), "#FFF8DC"),
      HOT(TextureAsset.obtain("ui/49"), "#FFE066"),
      ELITE(TextureAsset.obtain("ui/50"), "#FF8F80");

      public TextureAsset icon;
      public String numberColor;

      RegionType(TextureAsset icon, String numberColor) {
         this.icon = icon;
         this.numberColor = numberColor;
      }

   }
}
