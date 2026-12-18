package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.CompositeSprite;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.tower.TowerData;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.tower.TowerWindow;

/**
 * HUD components for the 50-Floor Cultivation Tower ("Cổ Tháp Lạc Việt"):
 * 100% synced with native LGLV carved wood / bamboo / jade HUD textures (ui/10..12, ui/13, ui/54..56, ui/220).
 */
public final class TowerHudWidget extends Group {

   private final RenderContext ctx;
   private final NinePatchAsset bannerFrame = NinePatchAsset.obtain("ui/13", 22);
   private final TextureAsset floorBadge = TextureAsset.obtain("ui/220");
   private final ShapeButton openBtn;
   private final ShapeButton nextFloorBtn;
   private float animTime = 0.0F;

   public TowerHudWidget(RenderContext renderContext) {
      this.ctx = renderContext;
      this.setSize((float) WorldConfig.VIEWPORT_WIDTH, (float) WorldConfig.VIEWPORT_HEIGHT);
      this.setTouchable(Touchable.childrenOnly);

      // 1-click "Cổ Tháp" carved wood pill button aligned pixel-perfect with MapToggleButton & RegionButton
      final CompositeSprite woodBtn = CompositeSprite.obtain("ui/10", "ui/11", "ui/12", false);
      this.openBtn = new ShapeButton(renderContext) {
         @Override
         public final void drawBackground() {
            if (this.isPressed()) {
               super.renderContext.setBatchColor(Color.LIGHT_GRAY);
            }
            float x = this.getX();
            float y = this.getY();
            float w = this.getWidth();
            float h = this.getHeight();
            super.renderContext.drawCompositeSprite(woodBtn, x, y, w, h, Anchor.BOTTOM_LEFT);
            super.renderContext.resetBatchColor();

            super.renderContext.drawText(
               FontManager.DEFAULT_FONT, "Cổ Tháp",
               x + w * 0.5F, y + h / 1.8F, Anchor.CENTER, 22.0F, Color.WHITE
            );
            if (GameState.towerData.canClaimMilestone()) {
               ShapeDrawer sd = super.renderContext.getShapeDrawer();
               float r = 6.0F + 1.5F * (float) Math.sin(TowerHudWidget.this.animTime * 5.0F);
               sd.drawFilledCircle(x + w - 10.0F, y + h - 10.0F, r, Color.RED);
               sd.setColor(Color.WHITE);
            }
         }
      };
      this.openBtn.setSize(124.0F, 63.0F);
      boolean isIOS = Gdx.app.getType() == Application.ApplicationType.iOS;
      this.openBtn.setPosition(
         (float) (WorldConfig.VIEWPORT_WIDTH - (isIOS ? 710 : 654)),
         (float) (WorldConfig.VIEWPORT_HEIGHT - (isIOS ? 30 : 15)),
         18
      );
      this.openBtn.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            TowerWindow.open();
         }
      });
      this.addActor(this.openBtn);

      // Instant "QUA TẦNG TIẾP >>" native glossy emerald button shown when floor is cleared
      final CompositeSprite emeraldBtn = CompositeSprite.obtain("ui/54", "ui/55", "ui/56", false);
      this.nextFloorBtn = new ShapeButton(renderContext) {
         @Override
         public final void drawBackground() {
            if (this.isPressed()) {
               super.renderContext.setBatchColor(Color.LIGHT_GRAY);
            }
            super.renderContext.drawCompositeSprite(
               emeraldBtn, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT
            );
            super.renderContext.resetBatchColor();
            super.renderContext.drawTextColorName(
               FontManager.PLAIN_FONT, "QUA TẦNG TIẾP >>",
               this.getX() + this.getWidth() * 0.5F, this.getY() + this.getHeight() * 0.52F, Anchor.CENTER, 15.5F, "#FFFCE8"
            );
         }
      };
      this.nextFloorBtn.setBounds(
         (float) (WorldConfig.VIEWPORT_WIDTH / 2) - 108.0F,
         (float) (WorldConfig.VIEWPORT_HEIGHT - 144),
         216.0F,
         44.0F
      );
      this.nextFloorBtn.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            ServerPacketSender.getInstance().sendTowerNextFloor();
         }
      });
      this.nextFloorBtn.setVisible(false);
      this.addActor(this.nextFloorBtn);
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      this.animTime += Gdx.graphics.getDeltaTime();
      TowerData td = GameState.towerData;
      boolean onMap41 = GameMain.instance.getLoginScreen() != null
         && GameMain.instance.getLoginScreen().editorViewport != null
         && GameMain.instance.getLoginScreen().editorViewport.getId() == 41;
      boolean showBanner = onMap41 && td.inTower && td.activeFloor > 0;

      this.nextFloorBtn.setVisible(showBanner && td.floorCleared && td.activeFloor < 50);

      if (showBanner) {
         BitmapFont font = FontManager.PLAIN_FONT;
         float bw = 490.0F;
         float bh = 74.0F;
         float bx = (float) (WorldConfig.VIEWPORT_WIDTH / 2) - bw * 0.5F;
         float by = (float) (WorldConfig.VIEWPORT_HEIGHT - 94);

         this.ctx.drawNinePatch(this.bannerFrame, bx, by, bw, bh, Anchor.BOTTOM_LEFT);
         this.ctx.drawTextureSized(this.floorBadge, bx + 14.0F, by + 20.0F, 98.0F, 34.0F, Anchor.BOTTOM_LEFT);
         this.ctx.drawTextColorName(font, "Tầng " + td.activeFloor + "/50", bx + 63.0F, by + 37.0F, Anchor.CENTER, 14.5F, "#FFFBE6");

         String rawTitle = (td.floorTitle != null && !td.floorTitle.isEmpty())
            ? td.floorTitle.replace("—", "-")
            : ("Cổ Tháp Lạc Việt - Tầng " + td.activeFloor + "/50");
         this.ctx.drawTextColorName(font, rawTitle, bx + 124.0F, by + 50.0F, Anchor.MIDDLE_LEFT, 17.5F, td.bossFloor ? "#FF927E" : "#FFE694");

         int sec = td.liveSecondsLeft();
         String clock = String.format("%d:%02d", sec / 60, sec % 60);
         String sub = td.floorCleared
            ? "HOÀN THÀNH TẦNG " + td.activeFloor + "! Đang mở tầng tiếp theo..."
            : ("Quái còn lại: " + td.mobsRemaining + " / " + td.totalMobs + "   |   Thời gian: " + clock);
         this.ctx.drawTextColorName(font, sub, bx + 124.0F, by + 24.0F, Anchor.MIDDLE_LEFT, 15.0F, td.floorCleared ? "#90FF9E" : "#F2EAD6");
      }

      super.draw(batch, parentAlpha);
   }
}
