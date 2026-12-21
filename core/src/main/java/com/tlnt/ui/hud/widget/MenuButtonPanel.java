package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.GamePanel;

public final class MenuButtonPanel extends GamePanel {
   public static final float PANEL_WIDTH = 364.0F;
   public static final float PANEL_HEIGHT = 288.0F;
   public MenuButtonPanel.MenuIconButton[][] buttonGrid;

   public MenuButtonPanel(RenderContext renderContext) {
      super(renderContext);
      this.setSize(PANEL_WIDTH, PANEL_HEIGHT);
      if (Gdx.app.getType() != Application.ApplicationType.iOS) {
         this.setPosition(
            (float)(WorldConfig.VIEWPORT_WIDTH - 15),
            (float)(WorldConfig.VIEWPORT_HEIGHT - 86),
            18
         );
      } else {
         this.setPosition(
            (float)(WorldConfig.VIEWPORT_WIDTH - 120),
            (float)(WorldConfig.VIEWPORT_HEIGHT - 100),
            18
         );
      }
      MenuButtonPanel panel = this;
      MenuButtonPanel.MenuIconButton[][] grid = new MenuButtonPanel.MenuIconButton[3][];
      MenuButtonPanel.MenuIconButton[] row = new MenuButtonPanel.MenuIconButton[4];
      row[0] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/82", "Nạp tiền");
      row[1] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/80", "Ký gửi");
      row[2] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/85", "Nhiệm vụ");
      row[3] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/79", "Phúc lợi");
      grid[0] = row;
      row = new MenuButtonPanel.MenuIconButton[4];
      row[0] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/84", "Tổ đội");
      row[1] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/86", "Bộ lạc");
      row[2] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/83", "Xếp hạng");
      row[3] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/76", "Hòm thư");
      grid[1] = row;
      row = new MenuButtonPanel.MenuIconButton[4];
      row[0] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/77", "Sự kiện");
      row[1] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/199", "Sưu tập");
      row[2] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/78", "Cẩm nang");
      row[3] = new MenuButtonPanel.MenuIconButton(super.renderContext, "ui/81", "Cài đặt");
      grid[2] = row;
      this.buttonGrid = grid;

      for (int i = 0; i < panel.buttonGrid.length; i++) {
         for (int j = 0; j < panel.buttonGrid[i].length; j++) {
            panel.add(panel.buttonGrid[i][j]).grow().uniform();
         }

         panel.row();
      }

      MenuButtonPanel.MenuIconButton[] buttons = panel.buttonGrid[0];
      buttons[0].addListener(new OpenRechargeWindowListener()); // ui/82 -> Recharge (decompiled C3642)
      buttons[1].addListener(new OpenQuestPartyWindowListener(panel));
      panel.buttonGrid[0][2]
         .addNotificationBadge(new MenuButtonVisibilityChecker(panel))
         .addListener(new QuestWindowClickListener(panel));
      buttons = panel.buttonGrid[0];
      buttons[3].addNotificationBadge(new GiftcodeBadgeChecker(panel)).addListener(new WelfareWindowClickListener(panel));
      buttons = panel.buttonGrid[1];
      buttons[0].addNotificationBadge(new MenuButtonNotificationChecker(panel)).addListener(new TeamWindowClickListener(panel));
      panel.buttonGrid[1][1].addListener(new OpenTribeWindowClickListener(panel));
      panel.buttonGrid[1][2].addListener(new OpenMailWindowListener(panel));
      buttons = panel.buttonGrid[1];
      buttons[3].addNotificationBadge(new MailBadgeChecker(panel)).addListener(new MailPopupClickListener(panel));
      panel.buttonGrid[2][1].addListener(new OpenTalentWindowClickListener(panel));
      panel.buttonGrid[2][2].addListener(new HandbookPopupClickListener(panel));
      panel.buttonGrid[2][3].addListener(new OpenRankWindowListener(panel));
      panel.buttonGrid[2][0].addListener(new EventPopupClickListener(panel));
   }

   public final MenuButtonPanel.MenuIconButton getRankButton(int row, int col) {
      return this.buttonGrid[2][3];
   }

   public class MenuIconButton extends ShapeButton {
      public TextureAsset icon;
      public String label;
      private final Color pillBg = new Color(0.10F, 0.06F, 0.03F, 0.82F);
      private final Color pillBorder = new Color(0.86F, 0.69F, 0.34F, 0.72F);

      public MenuIconButton(RenderContext renderContext, String iconPath, String label) {
         super(renderContext);
         this.icon = TextureAsset.obtain(iconPath);
         this.label = label;
      }

      public final MenuButtonPanel.MenuIconButton addNotificationBadge(TargetMarker.BadgeCondition condition) {
         TargetMarker marker = new TargetMarker(super.renderContext, condition);
         this.add(marker).size(15.0F).expand().top().right().padTop(6.0F).padRight(10.0F);
         return this;
      }

      @Override
      public final void draw(Batch batch, float parentAlpha) {
         float w = this.getWidth();
         float h = this.getHeight();
         float cx = this.getX() + w * 0.5F;
         float pillH = 21.0F;
         float iconSize = Math.min(w - 14.0F, h - pillH - 9.0F);
         float iconCy = this.getY() + h - iconSize * 0.5F - 3.0F;

         if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.LIGHT_GRAY);
         }

         super.renderContext.drawTextureSized(this.icon, cx, iconCy, iconSize, iconSize, Anchor.CENTER);
         super.renderContext.resetBatchColor();

         if (this.label != null && !this.label.isEmpty()) {
            float pillW = w - 6.0F;
            float pillX = this.getX() + 3.0F;
            float pillY = this.getY() + 2.0F;
            ShapeDrawer sd = super.renderContext.getShapeDrawer();
            sd.drawFilledRectangle(pillX, pillY, pillW, pillH, this.pillBg);
            sd.drawRectangle(pillX, pillY, pillW, pillH, this.pillBorder, 1.2F);
            sd.setColor(Color.WHITE);

            float textY = pillY + pillH * 0.52F;
            super.renderContext.drawTextRgba(
               FontManager.DEFAULT_FONT, this.label, cx + 1.0F, textY - 1.0F, Anchor.CENTER,
               13.5F, 0.04F, 0.02F, 0.01F, 0.92F
            );
            super.renderContext.drawTextRgba(
               FontManager.DEFAULT_FONT, this.label, cx, textY, Anchor.CENTER,
               13.5F, 1.0F, 0.96F, 0.80F, 1.0F
            );
         }

         super.drawChildren(batch, parentAlpha);
      }
   }
}
