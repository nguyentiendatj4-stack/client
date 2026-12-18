package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.CompositeSprite;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.item.Item;
import com.tlnt.model.mount.MountCatalog;
import com.tlnt.model.skill.LearnedSkill;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.ui.hud.GameHud;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.WindowType;
import com.tlnt.ui.window.tower.TowerWindow;
import com.tlnt.world.entity.player.PlayerEntity;

/**
 * First-Time User Experience (FTUE) Visual Guidance Overlay for Lv 1-10 newcomers.
 * 100% synced with native LGLV carved jade-wood HUD frame (ui/13), glossy emerald button (ui/54..56), and native close icon (ui/65).
 */
public final class FtueGuideOverlay extends Group {

   private static final int STEP_NONE = 0;
   private static final int STEP_SKILL = 1;
   private static final int STEP_MOUNT = 2;
   private static final int STEP_ENHANCE = 3;
   private static final int STEP_TOWER = 4;

   private final RenderContext ctx;
   private final GameHud hud;
   private final NinePatchAsset bannerFrame = NinePatchAsset.obtain("ui/13", 22);
   private final ShapeButton actionBtn;
   private final ShapeButton dismissBtn;
   private float animTime = 0.0F;
   private int activeStep = STEP_NONE;
   private static final Color RING_TMP = new Color();

   public FtueGuideOverlay(RenderContext renderContext, GameHud hud) {
      this.ctx = renderContext;
      this.hud = hud;
      this.setSize((float) WorldConfig.VIEWPORT_WIDTH, (float) WorldConfig.VIEWPORT_HEIGHT);
      this.setTouchable(Touchable.childrenOnly);

      float bw = 590.0F;
      float bx = (float) (WorldConfig.VIEWPORT_WIDTH / 2) - bw * 0.5F;
      float by = 112.0F;

      final CompositeSprite emeraldBtn = CompositeSprite.obtain("ui/54", "ui/55", "ui/56", false);
      this.actionBtn = new ShapeButton(renderContext) {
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
               FontManager.PLAIN_FONT,
               actionLabel(FtueGuideOverlay.this.activeStep),
               this.getX() + this.getWidth() * 0.5F,
               this.getY() + this.getHeight() * 0.52F,
               Anchor.CENTER,
               14.5F,
               "#FFFDE4"
            );
         }
      };
      this.actionBtn.setBounds(bx + bw - 178.0F, by + 15.0F, 126.0F, 38.0F);
      this.actionBtn.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            triggerStepAction(FtueGuideOverlay.this.activeStep);
         }
      });
      this.addActor(this.actionBtn);

      final TextureAsset closeTex = TextureAsset.obtain("ui/65");
      this.dismissBtn = new ShapeButton(renderContext) {
         @Override
         public final void drawBackground() {
            if (this.isPressed()) {
               super.renderContext.setBatchColor(Color.LIGHT_GRAY);
            }
            super.renderContext.drawTextureSized(
               closeTex, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT
            );
            super.renderContext.resetBatchColor();
         }
      };
      this.dismissBtn.setBounds(bx + bw - 44.0F, by + 18.0F, 32.0F, 32.0F);
      this.dismissBtn.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            Settings.saveHideFtueGuide(true);
         }
      });
      this.addActor(this.dismissBtn);
   }

   private static int computeActiveStep() {
      if (Settings.hideFtueGuide) {
         return STEP_NONE;
      }
      PlayerEntity player = PlayerEntity.getInstance();
      if (player == null || player.POOL2 == null) {
         return STEP_NONE;
      }
      int level = player.POOL2.level;
      if (level <= 0 || level > 10) {
         return STEP_NONE;
      }

      int equippedSkills = 0;
      if (GameState.skillBarSkills != null) {
         for (int i = 0; i < GameState.skillBarSkills.size; i++) {
            LearnedSkill s = GameState.skillBarSkills.get(i);
            if (s != null && s.skill != null) {
               equippedSkills++;
            }
         }
      }
      if (equippedSkills < 2 && GameState.learnedSkills != null && GameState.learnedSkills.size >= 2) {
         return STEP_SKILL;
      }

      if (GameState.mountData != null && GameState.mountData.isFeatureUnlocked() && GameState.mountData.mode == MountCatalog.MODE_REST) {
         return STEP_MOUNT;
      }

      boolean hasEnhanced = false;
      if (GameState.inventory != null && GameState.inventory.equipmentSlots != null) {
         for (int i = 0; i < GameState.inventory.equipmentSlots.size; i++) {
            Item it = GameState.inventory.equipmentSlots.get(i);
            if (it != null && it.starCount >= 1) {
               hasEnhanced = true;
               break;
            }
         }
      }
      if (!hasEnhanced) {
         return STEP_ENHANCE;
      }

      if (GameState.towerData != null && GameState.towerData.highestFloor <= 0) {
         return STEP_TOWER;
      }

      return STEP_NONE;
   }

   private static String stepMessage(int step) {
      switch (step) {
         case STEP_SKILL:
            return "Bước 1/4: Lắp kỹ năng vào phím tắt để ra chiêu nhanh!";
         case STEP_MOUNT:
            return "Bước 2/4: Triệu hồi Linh Thú để tăng tốc chạy & lực chiến!";
         case STEP_ENHANCE:
            return "Bước 3/4: Ghé Lò Rèn cường hóa trang bị +1 đầu tiên!";
         case STEP_TOWER:
            return "Bước 4/4: Thử sức Tầng 1 Cổ Tháp Lạc Việt nhận quà!";
         default:
            return "";
      }
   }

   private static String actionLabel(int step) {
      switch (step) {
         case STEP_SKILL:
            return "Lắp Kỹ Năng";
         case STEP_MOUNT:
            return "Cưỡi Linh Thú";
         case STEP_ENHANCE:
            return "Mở Bản Đồ";
         case STEP_TOWER:
            return "Mở Cổ Tháp";
         default:
            return "Xem";
      }
   }

   private static void triggerStepAction(int step) {
      if (GameMain.instance == null || GameMain.instance.getLoginScreen() == null) {
         return;
      }
      switch (step) {
         case STEP_SKILL:
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.SHORTCUT_SKILL);
            break;
         case STEP_MOUNT:
            if (GameState.mountData != null && GameState.mountData.isFeatureUnlocked()) {
               ServerPacketSender.getInstance().sendMountSetMode(MountCatalog.MODE_RIDE);
            } else {
               GameMain.postFloatingMessage(MountCatalog.LOCKED_NOTICE);
            }
            break;
         case STEP_ENHANCE:
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.MINI_MAP_POPUP);
            break;
         case STEP_TOWER:
            TowerWindow.open();
            break;
         default:
            break;
      }
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      this.animTime += Gdx.graphics.getDeltaTime();
      this.activeStep = computeActiveStep();
      boolean visible = (this.activeStep != STEP_NONE);
      this.actionBtn.setVisible(visible);
      this.dismissBtn.setVisible(visible);
      if (!visible) {
         return;
      }

      ShapeDrawer sd = this.ctx.getShapeDrawer();
      BitmapFont font = FontManager.PLAIN_FONT;

      // 1) Pulsing golden highlight ring + animated arrow pointing at target HUD element
      drawTargetHighlight(sd, this.activeStep);

      // 2) Native LGLV jade-leaf gold-framed HUD banner (ui/13)
      float bw = 590.0F;
      float bh = 68.0F;
      float bx = (float) (WorldConfig.VIEWPORT_WIDTH / 2) - bw * 0.5F;
      float by = 112.0F;

      this.ctx.drawNinePatch(this.bannerFrame, bx, by, bw, bh, Anchor.BOTTOM_LEFT);
      this.ctx.drawTextColorName(font, "HƯỚNG DẪN TÂN THỦ (LV 1-10)", bx + 20.0F, by + 47.0F, Anchor.MIDDLE_LEFT, 14.0F, "#FFE68F");
      this.ctx.drawTextColorName(font, stepMessage(this.activeStep), bx + 20.0F, by + 23.0F, Anchor.MIDDLE_LEFT, 15.0F, "#F6EFE0");

      super.draw(batch, parentAlpha);
   }

   private void drawTargetHighlight(ShapeDrawer sd, int step) {
      float cx;
      float cy;
      float r;
      if (step == STEP_SKILL && this.hud.skillBar != null && this.hud.skillBar.skillButtons != null && this.hud.skillBar.skillButtons.length > 1) {
         SkillButton sb = this.hud.skillBar.skillButtons[1];
         cx = this.hud.skillBar.getX() + sb.getX() + sb.getWidth() * 0.5F;
         cy = this.hud.skillBar.getY() + sb.getY() + sb.getHeight() * 0.5F;
         r = 56.0F;
      } else if (step == STEP_MOUNT && this.hud.playerPortrait != null) {
         cx = this.hud.playerPortrait.getX() + this.hud.playerPortrait.getWidth() * 0.5F;
         cy = this.hud.playerPortrait.getY() + this.hud.playerPortrait.getHeight() * 0.5F;
         r = 52.0F;
      } else if (step == STEP_TOWER) {
         cx = (float) (WorldConfig.VIEWPORT_WIDTH - 654) - 62.0F;
         cy = (float) (WorldConfig.VIEWPORT_HEIGHT - 15) - 31.5F;
         r = 46.0F;
      } else {
         cx = (float) (WorldConfig.VIEWPORT_WIDTH - 583) - 31.5F;
         cy = (float) (WorldConfig.VIEWPORT_HEIGHT - 15) - 31.5F;
         r = 40.0F;
      }

      float w1 = (this.animTime * 1.15F) % 1.0F;
      RING_TMP.set(1.0F, 0.84F, 0.22F, (1.0F - w1) * 0.95F);
      sd.setColor(RING_TMP);
      sd.drawCircle(cx, cy, r + w1 * 24.0F, 3.2F);

      float w2 = ((this.animTime * 1.15F) + 0.5F) % 1.0F;
      RING_TMP.set(1.0F, 0.96F, 0.65F, (1.0F - w2) * 0.80F);
      sd.setColor(RING_TMP);
      sd.drawCircle(cx, cy, r + w2 * 24.0F, 2.2F);

      float bounce = Math.abs(MathUtils.sin(this.animTime * 5.0F)) * 12.0F;
      boolean pointDown = (cy < WorldConfig.VIEWPORT_HEIGHT * 0.5F);
      float tipY = pointDown ? (cy + r + 10.0F + bounce) : (cy - r - 10.0F - bounce);
      float baseY = pointDown ? (tipY + 26.0F) : (tipY - 26.0F);
      RING_TMP.set(1.0F, 0.88F, 0.24F, 0.98F);
      sd.setColor(RING_TMP);
      sd.drawLine(cx, baseY, cx, tipY, 5.0F);
      sd.drawLine(cx - 12.0F, pointDown ? tipY + 12.0F : tipY - 12.0F, cx, tipY, 4.5F);
      sd.drawLine(cx + 12.0F, pointDown ? tipY + 12.0F : tipY - 12.0F, cx, tipY, 4.5F);
      sd.setColor(Color.WHITE);
   }
}
