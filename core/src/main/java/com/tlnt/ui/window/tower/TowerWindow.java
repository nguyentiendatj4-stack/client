package com.tlnt.ui.window.tower;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.CompositeSprite;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.tower.TowerData;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.widget.ScrollPaneFactory;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.GamePanel;
import com.tlnt.ui.window.WindowType;
import com.tlnt.ui.window.action.TabbedWindow;

/**
 * Cửa sổ "Cổ Tháp Lạc Việt - Tháp Luyện Công 50 Tầng" (Map #41, Opcode 102).
 * Đồng bộ 100% bộ giao diện gỗ/tre/giấy cổ LGLV (ui/100, ui/13, ui/99, ui/137, ui/10..12, ui/54..59, ui/8..9, ui/220).
 */
public final class TowerWindow extends TabbedWindow {

   public TowerWindow(RenderContext ctx) {
      super(ctx, WindowType.TOWER_POPUP);
      // Center symmetrically inside the 1525 x 919 bamboo frame (139px equal margin left/right)
      this.contentGroup.setBounds(139.0F, 134.0F, 1247.0F, 656.0F);
      this.addTab("Cổ Tháp", "icon/985", new TowerPanel(super.renderContext));
      this.tabNavTable.setVisible(false);
   }

   public static void open() {
      GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.TOWER_POPUP);
      ServerPacketSender.getInstance().sendTowerRequestState();
   }

   @Override
   public final void onOpen() {
      super.onOpen();
      ServerPacketSender.getInstance().sendTowerRequestState();
   }

   // Native LGLV warm palette matching WorldBossWindow & CharacterWindow
   private static final String BROWN_TITLE = "#6B3816";
   private static final String BROWN_TEXT = "#4B2D1B";
   private static final String MUTED_TEXT = "#795B40";
   private static final String GOLD_LIGHT = "#FFE89A";
   private static final String CREAM_LIGHT = "#F8EED8";
   private static final String BOSS_RED = "#B22218";
   private static final Color DISABLED_TINT = new Color(0.68F, 0.65F, 0.60F, 0.90F);
   private static final Color PRESSED_TINT = new Color(0.82F, 0.80F, 0.78F, 1.0F);
   private static final Color DIVIDER = new Color(0.82F, 0.68F, 0.44F, 0.45F);
   private static final Color ROW_ALT = new Color(0.92F, 0.85F, 0.72F, 0.48F);
   private static final Color ROW_SELF = new Color(0.98F, 0.86F, 0.50F, 0.62F);

   private static final class TowerPanel extends GamePanel {
      private final NinePatchAsset cardParchment = NinePatchAsset.obtain("ui/100", 30);
      private final NinePatchAsset cardDarkLeaf = NinePatchAsset.obtain("ui/13", 22);
      private final NinePatchAsset cardDarkWood = NinePatchAsset.obtain("ui/99", 24);
      private final NinePatchAsset headerPlaque = NinePatchAsset.obtain("ui/137", 18);
      private final CompositeSprite woodBar = CompositeSprite.obtain("ui/10", "ui/11", "ui/12", false);
      private final TextureAsset progressTrack = TextureAsset.obtain("ui/9");
      private final TextureAsset progressFill = TextureAsset.obtain("ui/8");
      private final TextureAsset badgePill = TextureAsset.obtain("ui/220");
      private final TextureAsset crownIcon = TextureAsset.obtain("ui/83");

      private int selectedStartFloor = 0; // 0 = auto continue highest+1
      private int lastVersion = -1;
      private float animTime = 0.0F;
      private final Table rankListTable;

      public TowerPanel(RenderContext ctx) {
         super(ctx);
         this.setSize(1247.0F, 656.0F);

         // Checkpoint pills: 2 neat rows of native 3-slice carved buttons
         int[] floors = {0, 1, 6, 11, 16, 21, 26, 31, 36, 41, 46};
         for (int i = 0; i < floors.length; i++) {
            final int f = floors[i];
            CheckpointButton btn = new CheckpointButton(ctx, f);
            int col = i % 6;
            int row = i / 6;
            btn.setBounds(34.0F + col * 114.0F, 412.0F - row * 44.0F, 108.0F, 38.0F);
            btn.addListener(new ClickListener() {
               @Override
               public void clicked(InputEvent event, float x, float y) {
                  TowerData td = GameState.towerData;
                  int maxUnlocked = Math.min(50, Math.max(1, td.highestFloor + 1));
                  if (f == 0 || f <= maxUnlocked) {
                     TowerPanel.this.selectedStartFloor = f;
                  }
               }
            });
            this.addActor(btn);
         }

         // Claim Milestone Button (glossy amber native pill)
         CompositeSprite amberBtn = CompositeSprite.obtain("ui/57", "ui/58", "ui/59", false);
         CompositeSprite emeraldBtn = CompositeSprite.obtain("ui/54", "ui/55", "ui/56", false);
         CompositeSprite woodBtn = CompositeSprite.obtain("ui/10", "ui/11", "ui/12", false);

         NativeActionButton claimBtn = new NativeActionButton(ctx, "NHẬN RƯƠNG MỐC", amberBtn, 16.5F) {
            @Override
            protected boolean isEnabledAction() {
               return GameState.towerData.canClaimMilestone();
            }
         };
         claimBtn.setBounds(520.0F, 134.0F, 194.0F, 50.0F);
         claimBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               if (GameState.towerData.canClaimMilestone()) {
                  ServerPacketSender.getInstance().sendTowerClaimMilestone();
               }
            }
         });
         this.addActor(claimBtn);

         // Solo Challenge Button (glossy emerald native pill)
         NativeActionButton soloBtn = new NativeActionButton(ctx, "KHIÊU CHIẾN ĐƠN", emeraldBtn, 17.5F) {
            @Override
            protected String dynamicLabel() {
               return GameState.towerData.inTower ? "VÀO LẠI CỔ THÁP" : "KHIÊU CHIẾN ĐƠN";
            }
         };
         soloBtn.setBounds(34.0F, 34.0F, 232.0F, 58.0F);
         soloBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               ServerPacketSender.getInstance().sendTowerEnter(false, TowerPanel.this.selectedStartFloor);
               GameMain.instance.getLoginScreen().debugScrollPane.closeWindowByType(WindowType.TOWER_POPUP);
            }
         });
         this.addActor(soloBtn);

         // Party Challenge Button (glossy amber native pill)
         NativeActionButton partyBtn = new NativeActionButton(ctx, "KHIÊU CHIẾN TỔ ĐỘI", amberBtn, 17.5F);
         partyBtn.setBounds(280.0F, 34.0F, 246.0F, 58.0F);
         partyBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               ServerPacketSender.getInstance().sendTowerEnter(true, TowerPanel.this.selectedStartFloor);
               GameMain.instance.getLoginScreen().debugScrollPane.closeWindowByType(WindowType.TOWER_POPUP);
            }
         });
         this.addActor(partyBtn);

         // Leave Tower Button (native carved wood pill)
         NativeActionButton leaveBtn = new NativeActionButton(ctx, "RỜI CỔ THÁP", woodBtn, 16.5F) {
            @Override
            protected boolean isEnabledAction() {
               return GameState.towerData.inTower;
            }
         };
         leaveBtn.setBounds(540.0F, 34.0F, 178.0F, 58.0F);
         leaveBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               if (GameState.towerData.inTower) {
                  ServerPacketSender.getInstance().sendTowerLeave();
               }
            }
         });
         this.addActor(leaveBtn);

         // Right Column: Weekly Top 20 ScrollPane
         this.rankListTable = new Table();
         this.rankListTable.top().left();
         ScrollPane scroll = ScrollPaneFactory.createScrollPane(this.rankListTable);
         scroll.setBounds(774.0F, 36.0F, 444.0F, 492.0F);
         scroll.setScrollingDisabled(true, false);
         scroll.setOverscroll(false, false);
         this.addActor(scroll);
         rebuildRankTable();
      }

      private void rebuildRankTable() {
         this.rankListTable.clear();
         TowerData td = GameState.towerData;
         this.lastVersion = td.version;
         if (td.weeklyRank.size == 0) {
            RankRow empty = new RankRow(super.renderContext, null, 0);
            this.rankListTable.add(empty).size(436.0F, 64.0F).row();
            return;
         }
         for (int i = 0; i < td.weeklyRank.size; i++) {
            TowerData.RankEntry e = td.weeklyRank.get(i);
            RankRow row = new RankRow(super.renderContext, e, i);
            this.rankListTable.add(row).size(436.0F, 40.0F).padBottom(4.0F).row();
         }
      }

      @Override
      public final void draw(Batch batch, float parentAlpha) {
         this.animTime += Gdx.graphics.getDeltaTime();
         TowerData td = GameState.towerData;
         if (td.version != this.lastVersion) {
            rebuildRankTable();
         }

         RenderContext ctx = super.renderContext;
         BitmapFont font = FontManager.PLAIN_FONT;
         float ox = this.getX();
         float oy = this.getY();

         // 1) Left main ornate LGLV lotus-wood parchment panel
         ctx.drawNinePatch(this.cardParchment, ox + 10.0F, oy + 10.0F, 732.0F, 636.0F, Anchor.BOTTOM_LEFT);

         // Header carved mahogany plaque
         ctx.drawNinePatch(this.headerPlaque, ox + 30.0F, oy + 558.0F, 692.0F, 70.0F, Anchor.BOTTOM_LEFT);
         ctx.drawTextColorName(font, "CỔ THÁP LẠC VIỆT - THÁP LUYỆN CÔNG 50 TẦNG", ox + 376.0F, oy + 607.0F, Anchor.CENTER, 22.0F, GOLD_LIGHT);
         String subStats = "Kỷ lục: Tầng " + td.highestFloor + "/50   |   Tuần này: Tầng " + td.weeklyFloor
            + (td.myRank > 0 ? " (Hạng #" + td.myRank + ")" : " (Chưa xếp hạng)");
         ctx.drawTextColorName(font, subStats, ox + 376.0F, oy + 577.0F, Anchor.CENTER, 15.5F, CREAM_LIGHT);

         // Native progress bar (ui/9 track + ui/8 fill)
         float barX = ox + 34.0F;
         float barY = oy + 514.0F;
         float barW = 684.0F;
         float barH = 30.0F;
         ctx.drawTextureSized(this.progressTrack, barX, barY, barW, barH, Anchor.BOTTOM_LEFT);
         float ratio = Math.max(0.0F, Math.min(1.0F, td.highestFloor / 50.0F));
         if (ratio > 0.01F) {
            float fillW = (barW - 10.0F) * ratio;
            ctx.drawTextureSized(this.progressFill, barX + 5.0F, barY + 4.0F, fillW, barH - 8.0F, Anchor.BOTTOM_LEFT);
         }
         ctx.drawTextColorName(font, "Tiến độ chinh phục: " + td.highestFloor + " / 50 Tầng", barX + barW * 0.5F, barY + barH * 0.5F, Anchor.CENTER, 15.0F, "#FFF9E4");

         // Checkpoint section caption + subtle divider
         ctx.drawTextColorName(font, "Chọn mốc tầng xuất phát (mở khóa theo kỷ lục cá nhân):", ox + 34.0F, oy + 468.0F, Anchor.BOTTOM_LEFT, 16.0F, BROWN_TITLE);
         ctx.drawLine(ox + 34.0F, oy + 462.0F, 684.0F, 1.5F, DIVIDER);

         // Target Floor Preview Card (native parchment/leaf card + jade badge pill!)
         int previewFloor = this.selectedStartFloor > 0
            ? this.selectedStartFloor
            : Math.min(50, Math.max(1, td.highestFloor + 1));
         boolean bossFloor = (previewFloor % 5 == 0);
         ctx.drawNinePatch(this.cardParchment, ox + 30.0F, oy + 216.0F, 692.0F, 138.0F, Anchor.BOTTOM_LEFT);

         ctx.drawTextureSized(this.badgePill, ox + 46.0F, oy + 310.0F, 126.0F, 32.0F, Anchor.BOTTOM_LEFT);
         ctx.drawTextColorName(font, "TẦNG " + previewFloor + "/50", ox + 109.0F, oy + 326.0F, Anchor.CENTER, 14.5F, "#FFFBE6");

         String floorHead = bossFloor
            ? "TẦNG BOSS GÁC THÁP (Cấp quái ~" + Math.min(100, 8 + previewFloor * 2) + ")"
            : "Khiêu chiến Đợt Quái (Cấp quái ~" + Math.min(100, 8 + previewFloor * 2) + ")";
         ctx.drawTextColorName(font, floorHead, ox + 184.0F, oy + 326.0F, Anchor.MIDDLE_LEFT, 18.0F, bossFloor ? BOSS_RED : BROWN_TITLE);
         ctx.drawTextColorName(font, "+ Giới hạn: 3 phút / tầng  |  Hỗ trợ Đơn & Tổ đội cùng tiến tầng", ox + 50.0F, oy + 290.0F, Anchor.MIDDLE_LEFT, 15.0F, BROWN_TEXT);
         ctx.drawTextColorName(font, "+ Quà vượt tầng: Vàng, EXP nhân vật, EXP Linh Thú, Đá Cường Hóa", ox + 50.0F, oy + 264.0F, Anchor.MIDDLE_LEFT, 15.0F, BROWN_TEXT);
         ctx.drawTextColorName(font, "+ Mỗi 5 tầng (5, 10... 50): Boss có Vòng Cảnh Báo + Rương Hiếm & Lam Thạch!", ox + 50.0F, oy + 238.0F, Anchor.MIDDLE_LEFT, 15.0F, BOSS_RED);

         // Boss Milestone Card (native carved dark-wood frame ui/99 + native icon!)
         ctx.drawNinePatch(this.cardDarkWood, ox + 30.0F, oy + 114.0F, 692.0F, 90.0F, Anchor.BOTTOM_LEFT);
         ctx.drawTextureSized(this.crownIcon, ox + 44.0F, oy + 128.0F, 62.0F, 62.0F, Anchor.BOTTOM_LEFT);
         int nextMile = td.nextMilestoneFloor();
         if (nextMile > 0) {
            ctx.drawTextColorName(font, "RƯƠNG MỐC BOSS - TẦNG " + nextMile, ox + 116.0F, oy + 176.0F, Anchor.MIDDLE_LEFT, 17.5F, GOLD_LIGHT);
            String mileDesc = td.canClaimMilestone()
               ? "Đã đủ điều kiện! Nhận Lam Thạch + Đá Cường Hóa + Rương Hiếm!"
               : "Chinh phục Tầng " + nextMile + " (" + td.highestFloor + "/" + nextMile + ") để nhận quà mốc.";
            ctx.drawTextColorName(font, mileDesc, ox + 116.0F, oy + 144.0F, Anchor.MIDDLE_LEFT, 14.5F, td.canClaimMilestone() ? "#90FF9E" : CREAM_LIGHT);
         } else {
            ctx.drawTextColorName(font, "ĐÃ NHẬN TRỌN BỘ 10 MỐC BOSS CỔ THÁP LẠC VIỆT!", ox + 116.0F, oy + 159.0F, Anchor.MIDDLE_LEFT, 17.0F, "#90FF9E");
         }

         // 2) Right Column: Weekly Top 20 Leaderboard (native lotus-wood parchment panel!)
         ctx.drawNinePatch(this.cardParchment, ox + 754.0F, oy + 10.0F, 484.0F, 636.0F, Anchor.BOTTOM_LEFT);
         ctx.drawNinePatch(this.headerPlaque, ox + 772.0F, oy + 576.0F, 448.0F, 52.0F, Anchor.BOTTOM_LEFT);
         ctx.drawTextColorName(font, "BẢNG XẾP HẠNG TUẦN (TOP 20)", ox + 996.0F, oy + 602.0F, Anchor.CENTER, 19.5F, GOLD_LIGHT);

         // Native wood bar strip for table columns
         ctx.drawCompositeSprite(this.woodBar, ox + 772.0F, oy + 534.0F, 448.0F, 34.0F, Anchor.BOTTOM_LEFT);
         ctx.drawTextColorName(font, "Hạng", ox + 806.0F, oy + 551.0F, Anchor.CENTER, 14.5F, "#FFF5DC");
         ctx.drawTextColorName(font, "Hiệp Khách", ox + 926.0F, oy + 551.0F, Anchor.CENTER, 14.5F, "#FFF5DC");
         ctx.drawTextColorName(font, "Tầng", ox + 1094.0F, oy + 551.0F, Anchor.CENTER, 14.5F, "#FFF5DC");
         ctx.drawTextColorName(font, "Thời gian", ox + 1176.0F, oy + 551.0F, Anchor.CENTER, 14.5F, "#FFF5DC");

         super.draw(batch, parentAlpha);
      }

      private final class CheckpointButton extends ShapeButton {
         private final CompositeSprite selectedSprite = CompositeSprite.obtain("ui/57", "ui/58", "ui/59", false);
         private final CompositeSprite normalSprite = CompositeSprite.obtain("ui/10", "ui/11", "ui/12", false);
         private final int floor;

         public CheckpointButton(RenderContext ctx, int floor) {
            super(ctx);
            this.floor = floor;
         }

         @Override
         public final void drawBackground() {
            TowerData td = GameState.towerData;
            int maxUnlocked = Math.min(50, Math.max(1, td.highestFloor + 1));
            boolean unlocked = (this.floor == 0 || this.floor <= maxUnlocked);
            boolean selected = (TowerPanel.this.selectedStartFloor == this.floor);

            if (!unlocked) {
               super.renderContext.setBatchColor(DISABLED_TINT);
            } else if (this.isPressed()) {
               super.renderContext.setBatchColor(PRESSED_TINT);
            }
            super.renderContext.drawCompositeSprite(
               selected ? this.selectedSprite : this.normalSprite,
               this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT
            );
            super.renderContext.resetBatchColor();

            String label = this.floor == 0 ? "Tiếp tục" : "Tầng " + this.floor;
            String colorHex = !unlocked ? "#D4CCB8" : (selected ? "#FFFCE8" : "#FFF3D6");
            super.renderContext.drawTextColorName(
               FontManager.PLAIN_FONT, label,
               this.getX() + this.getWidth() * 0.5F, this.getY() + this.getHeight() * 0.52F, Anchor.CENTER, 14.5F, colorHex
            );
         }
      }
   }

   private static class NativeActionButton extends ShapeButton {
      private final String label;
      private final CompositeSprite sprite;
      private final float fontSize;

      public NativeActionButton(RenderContext ctx, String label, CompositeSprite sprite, float fontSize) {
         super(ctx);
         this.label = label;
         this.sprite = sprite;
         this.fontSize = fontSize;
      }

      protected boolean isEnabledAction() {
         return true;
      }

      protected String dynamicLabel() {
         return this.label;
      }

      @Override
      public final void drawBackground() {
         boolean enabled = isEnabledAction();
         if (!enabled) {
            super.renderContext.setBatchColor(DISABLED_TINT);
         } else if (this.isPressed()) {
            super.renderContext.setBatchColor(PRESSED_TINT);
         }
         super.renderContext.drawCompositeSprite(
            this.sprite, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT
         );
         super.renderContext.resetBatchColor();
         super.renderContext.drawTextColorName(
            FontManager.PLAIN_FONT,
            dynamicLabel(),
            this.getX() + this.getWidth() * 0.5F,
            this.getY() + this.getHeight() * 0.52F,
            Anchor.CENTER,
            this.fontSize,
            enabled ? "#FFFDF2" : "#DDD6C5"
         );
      }
   }

   private static final class RankRow extends ShapeButton {
      private final TowerData.RankEntry entry;
      private final int idx;

      public RankRow(RenderContext ctx, TowerData.RankEntry entry, int idx) {
         super(ctx);
         this.entry = entry;
         this.idx = idx;
      }

      @Override
      public final void drawBackground() {
         BitmapFont font = FontManager.PLAIN_FONT;
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();

         if (this.entry == null) {
            super.renderContext.drawTextColorName(font, "Chưa có ai chinh phục Cổ Tháp tuần này!", x + w * 0.5F, y + h * 0.5F, Anchor.CENTER, 16.0F, MUTED_TEXT);
            return;
         }

         boolean isSelf = com.tlnt.world.entity.player.PlayerEntity.getInstance() != null
            && this.entry.playerId == com.tlnt.world.entity.player.PlayerEntity.getInstance().getId();
         if (isSelf || this.idx % 2 == 0) {
            super.renderContext.getShapeDrawer().drawFilledRectangle(x, y, w, h, isSelf ? ROW_SELF : ROW_ALT);
         }
         super.renderContext.drawLine(x, y, w, 1.0F, DIVIDER);

         String rankColor = this.entry.rank == 1 ? "#C47500" : (this.entry.rank == 2 ? "#546674" : (this.entry.rank == 3 ? "#9E511E" : BROWN_TEXT));
         String rankText = "#" + this.entry.rank;
         int mins = this.entry.timeSec / 60;
         int secs = this.entry.timeSec % 60;
         String timeText = String.format("%d:%02d", mins, secs);

         super.renderContext.drawTextColorName(font, rankText, x + 32.0F, y + h * 0.5F, Anchor.CENTER, 15.5F, rankColor);
         super.renderContext.drawTextColorName(font, this.entry.name, x + 154.0F, y + h * 0.5F, Anchor.CENTER, 15.5F, BROWN_TEXT);
         super.renderContext.drawTextColorName(font, "Tầng " + this.entry.floor, x + 320.0F, y + h * 0.5F, Anchor.CENTER, 15.5F, BOSS_RED);
         super.renderContext.drawTextColorName(font, timeText, x + 400.0F, y + h * 0.5F, Anchor.CENTER, 14.5F, MUTED_TEXT);
      }
   }
}
