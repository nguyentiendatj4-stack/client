package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.ui.window.GamePanel;

/**
 * Live Action-RPG Combo Counter HUD widget anchored cleanly below MenuButtonPanel (zero overlap).
 * 100% synced with native LGLV HUD assets: carved jade-leaf wood frame (ui/13),
 * flaming crossed-swords combat emblem (ui/33), and carved wooden bar trough (ui/9).
 */
public final class ComboCounterWidget extends GamePanel {

   private static final float COMBO_TIMEOUT = 4.0F;
   private static final float CARD_W = 256.0F;
   private static final float CARD_H = 94.0F;
   private static final float MENU_GAP = 24.0F;
   private static ComboCounterWidget instance;

   private final NinePatchAsset framePatch = NinePatchAsset.obtain("ui/13", 22);
   private final TextureAsset swordCrest = TextureAsset.obtain("ui/33");
   private final TextureAsset barTrough = TextureAsset.obtain("ui/9");

   private int comboCount;
   private float decayLeft;
   private float popAnim;
   private boolean lastWasCrit;
   private final Color tmpTint = new Color();
   private final Color tmpHighlight = new Color();

   public ComboCounterWidget(RenderContext ctx) {
      super(ctx);
      instance = this;
      this.setSize(CARD_W, CARD_H);
      this.syncHudPosition();
      this.setTouchable(Touchable.disabled);
   }

   private void syncHudPosition() {
      boolean isIOS = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.iOS;
      // Right-aligned pixel-perfect with MenuButtonPanel (right inset 15 Desktop / 120 iOS)
      float rightInset = isIOS ? 120.0F : 15.0F;
      // MenuButtonPanel spans top (VIEWPORT_HEIGHT - 86 / -100) down 258px -> bottom = VIEWPORT_HEIGHT - 344 / -358
      float menuBottomFromTop = (isIOS ? 100.0F : 86.0F) + 258.0F;
      float targetX = (float)WorldConfig.VIEWPORT_WIDTH - rightInset - CARD_W;
      float targetY = (float)WorldConfig.VIEWPORT_HEIGHT - menuBottomFromTop - MENU_GAP - CARD_H;
      this.setPosition(targetX, targetY);
   }

   public static void registerHit(boolean isCrit) {
      if (instance == null) {
         return;
      }
      instance.comboCount++;
      instance.decayLeft = COMBO_TIMEOUT;
      instance.popAnim = 1.0F;
      instance.lastWasCrit = isCrit;
      int c = instance.comboCount;
      if (c == 10 || c == 25 || c == 50 || c == 100) {
         com.tlnt.core.audio.AudioManager.playSound("lglv_combo_up");
      }
   }

   public static void resetCombo() {
      if (instance != null) {
         instance.comboCount = 0;
         instance.decayLeft = 0.0F;
         instance.popAnim = 0.0F;
         instance.lastWasCrit = false;
      }
   }

   @Override
   public void onUpdate(float delta) {
      this.syncHudPosition();
      if (this.comboCount > 0) {
         this.decayLeft -= delta;
         if (this.decayLeft <= 0.0F) {
            this.comboCount = 0;
            this.decayLeft = 0.0F;
            this.lastWasCrit = false;
         }
      }
      if (this.popAnim > 0.0F) {
         this.popAnim = Math.max(0.0F, this.popAnim - delta * 5.2F);
      }
   }

   @Override
   public void draw(Batch batch, float parentAlpha) {
      if (this.comboCount < 2) {
         return;
      }
      this.syncHudPosition();

      float alpha = MathUtils.clamp(this.decayLeft / 0.65F, 0.0F, 1.0F) * parentAlpha;
      float popSq = this.popAnim * this.popAnim;
      float numScale = 1.0F + 0.24F * popSq;
      float crestScale = 1.0F + 0.14F * popSq;
      float x = this.getX();
      float y = this.getY();
      float w = this.getWidth();
      float h = this.getHeight();

      String tierLabel;
      float r, g, b;
      if (this.comboCount >= 50) {
         tierLabel = "THẦN CẤP!";
         r = 1.0F; g = 0.32F; b = 0.24F;
      } else if (this.comboCount >= 25) {
         tierLabel = "VÔ SONG!";
         r = 0.88F; g = 0.50F; b = 1.0F;
      } else if (this.comboCount >= 10) {
         tierLabel = "CUỒNG PHONG!";
         r = 1.0F; g = 0.64F; b = 0.18F;
      } else {
         tierLabel = "LIÊN KÍCH!";
         r = 1.0F; g = 0.88F; b = 0.28F;
      }

      // 1. Native LGLV jade-leaf carved wood HUD card (ui/13) with smooth fade
      this.tmpTint.set(1.0F, 1.0F, 1.0F, 0.94F * alpha);
      super.renderContext.setBatchColor(this.tmpTint);
      super.renderContext.drawNinePatch(this.framePatch, x, y, w, h, Anchor.BOTTOM_LEFT);

      // 2. Native hand-painted flaming crossed-swords combat emblem (ui/33) on the left
      float crestCenterX = x + 40.0F;
      float crestCenterY = y + 57.0F;
      if (this.lastWasCrit && this.popAnim > 0.05F) {
         ShapeDrawer sd = super.renderContext.getShapeDrawer();
         this.tmpHighlight.set(1.0F, 0.90F, 0.40F, 0.72F * this.popAnim * alpha);
         sd.setColor(this.tmpHighlight);
         sd.drawCircle(crestCenterX, crestCenterY, 24.0F + (1.0F - this.popAnim) * 10.0F, 2.2F);
         sd.setColor(Color.WHITE);
      }
      if (this.swordCrest != null && this.swordCrest.getRegion() != null) {
         float crestSize = 52.0F * crestScale;
         this.tmpTint.set(1.0F, 1.0F, 1.0F, alpha);
         super.renderContext.setBatchColor(this.tmpTint);
         super.renderContext.drawTextureSized(this.swordCrest, crestCenterX, crestCenterY, crestSize, crestSize, Anchor.CENTER);
      }

      // 3. Native carved wooden bar trough (ui/9) at bottom with crisp glossy tier-colored fill inside inner groove
      float barX = x + 12.0F;
      float barY = y + 8.0F;
      float barW = w - 24.0F;
      float barH = 16.0F;
      this.tmpTint.set(1.0F, 1.0F, 1.0F, alpha);
      super.renderContext.setBatchColor(this.tmpTint);
      super.renderContext.drawTextureSized(this.barTrough, barX, barY, barW, barH, Anchor.BOTTOM_LEFT);
      super.renderContext.resetBatchColor();

      float ratio = MathUtils.clamp(this.decayLeft / COMBO_TIMEOUT, 0.0F, 1.0F);
      float innerMaxW = w - 60.0F;
      float fillW = innerMaxW * ratio;
      if (fillW > 1.0F) {
         ShapeDrawer sd = super.renderContext.getShapeDrawer();
         float innerX = x + 30.0F;
         float innerY = barY + 4.5F;
         float innerH = 6.5F;
         this.tmpTint.set(r, g, b, alpha);
         sd.drawFilledRectangle(innerX, innerY, fillW, innerH, this.tmpTint);
         // Subtle glossy top highlight strip matching native LGLV tube bars (ui/5..7)
         this.tmpHighlight.set(
            Math.min(1.0F, r + 0.35F),
            Math.min(1.0F, g + 0.35F),
            Math.min(1.0F, b + 0.35F),
            0.78F * alpha
         );
         sd.drawFilledRectangle(innerX, innerY + innerH - 2.2F, fillW, 2.2F, this.tmpHighlight);
         sd.setColor(Color.WHITE);
      }

      // 4. Right column: bold animated combo count + crisp Vietnamese tier label
      float textCenterX = x + 158.0F;
      String countText = this.comboCount + " HIT";
      super.renderContext.drawTextRgba(
         FontManager.CRIT_DAMAGE_FONT, countText, textCenterX + 2.0F, y + 48.0F, Anchor.BOTTOM_CENTER,
         34.0F * numScale, 0.12F, 0.05F, 0.02F, 0.88F * alpha
      );
      super.renderContext.drawTextRgba(
         FontManager.CRIT_DAMAGE_FONT, countText, textCenterX, y + 50.0F, Anchor.BOTTOM_CENTER,
         34.0F * numScale, r, g, b, alpha
      );

      String sub = this.lastWasCrit ? (tierLabel + " [BẠO]") : tierLabel;
      super.renderContext.drawTextRgba(
         FontManager.DEFAULT_FONT, sub, textCenterX + 1.0F, y + 29.0F, Anchor.BOTTOM_CENTER,
         16.5F, 0.10F, 0.04F, 0.01F, 0.85F * alpha
      );
      super.renderContext.drawTextRgba(
         FontManager.DEFAULT_FONT, sub, textCenterX, y + 30.0F, Anchor.BOTTOM_CENTER,
         16.5F, 1.0F, 0.96F, 0.82F, alpha
      );
   }
}
