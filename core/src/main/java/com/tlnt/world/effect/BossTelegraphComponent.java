package com.tlnt.world.effect;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.tlnt.core.GameMain;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.engine.physics.Entity;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;

/**
 * Sleek Ground-Hugging Boss Telegraph renderer for World Bosses, Mini Bosses & Tower Bosses.
 * Uses soft feathered crimson-coral ground runes and gliding energy ribbons (zero harsh boxes or yellow blocks)
 * so players can read deadly AoE / knockback attacks clearly while preserving the painted anime art style.
 */
public final class BossTelegraphComponent extends BaseComponent {

   public static final int SHAPE_RADIAL = 0;
   public static final int SHAPE_LANE = 1;
   private static final int RING_SEGMENTS = 36;

   private static final class Zone {
      int shape;
      float x;
      float y;
      float width;     // half-radiusX for RADIAL, full length for LANE
      float height;    // half-radiusY for RADIAL, ground ribbon half-height for LANE
      float dirX;      // +1 or -1 for LANE
      float elapsed;
      float duration;
      String label;
   }

   private final Array<Zone> activeZones = new Array<>();
   private static long lastWarningSfxMs = 0L;
   private final Color tmpInner = new Color();
   private final Color tmpOuter = new Color();
   private final Color tmpLineA = new Color();
   private final Color tmpLineB = new Color();

   public BossTelegraphComponent(Entity entity) {
      super(entity);
      // Draw cleanly above terrain (1,001,000) and ground shadows, right beneath bosses/players (5,000,000+)
      this.setRenderOrder(4_900_000.0F);
   }

   public void clear() {
      this.activeZones.clear();
   }

   public void addRadial(float cx, float cy, float radiusX, float durationSec, String label) {
      Zone z = new Zone();
      z.shape = SHAPE_RADIAL;
      z.x = cx;
      z.y = cy;
      z.width = Math.max(1.2F, radiusX);
      z.height = Math.max(0.24F, radiusX * 0.12F);
      z.dirX = 1.0F;
      z.elapsed = 0.0F;
      z.duration = Math.max(0.35F, durationSec);
      z.label = label;
      this.activeZones.add(z);
      playBossWarningSfx();
   }

   public void addLane(float startX, float y, float dirX, float length, float height, float durationSec, String label) {
      Zone z = new Zone();
      z.shape = SHAPE_LANE;
      z.x = startX;
      z.y = y;
      z.dirX = dirX < 0.0F ? -1.0F : 1.0F;
      z.width = Math.max(1.8F, length);
      // Keep lane telegraph strictly low-profile along the ground plane (never a tall screen-covering wall)
      z.height = Math.min(0.28F, Math.max(0.18F, height * 0.14F));
      z.elapsed = 0.0F;
      z.duration = Math.max(0.35F, durationSec);
      z.label = label;
      this.activeZones.add(z);
      playBossWarningSfx();
   }

   private static void playBossWarningSfx() {
      long now = System.currentTimeMillis();
      if (now - lastWarningSfxMs >= 450L) {
         lastWarningSfxMs = now;
         com.tlnt.core.audio.AudioManager.playSound("lglv_boss_warning");
      }
   }

   public static void spawnRadial(float cx, float cy, float radiusX, float durationSec, String label) {
      BossTelegraphComponent c = current();
      if (c != null) {
         c.addRadial(cx, cy, radiusX, durationSec, label);
      }
   }

   public static void spawnLane(float startX, float y, float dirX, float length, float height, float durationSec, String label) {
      BossTelegraphComponent c = current();
      if (c != null) {
         c.addLane(startX, y, dirX, length, height, durationSec, label);
      }
   }

   private static BossTelegraphComponent current() {
      LoginScreen ls = GameMain.instance == null ? null : GameMain.instance.getLoginScreen();
      if (ls == null || ls.editorViewport == null) {
         return null;
      }
      return ls.editorViewport.bossTelegraph;
   }

   @Override
   public void update(float delta) {
      for (int i = this.activeZones.size - 1; i >= 0; i--) {
         Zone z = this.activeZones.get(i);
         z.elapsed += delta;
         if (z.elapsed >= z.duration + 0.14F) {
            this.activeZones.removeIndex(i);
         }
      }
   }

   private void drawEllipseRing(ShapeDrawer sd, float cx, float cy, float rx, float ry, float lineWidth, Color color) {
      float packed = color.toFloatBits();
      float step = MathUtils.PI2 / (float)RING_SEGMENTS;
      float prevX = cx + rx;
      float prevY = cy;
      for (int s = 1; s <= RING_SEGMENTS; s++) {
         float ang = s * step;
         float nx = cx + MathUtils.cos(ang) * rx;
         float ny = cy + MathUtils.sin(ang) * ry;
         sd.drawLine(prevX, prevY, nx, ny, lineWidth, false, packed, packed);
         prevX = nx;
         prevY = ny;
      }
   }

   @Override
   public void render(RenderContext ctx) {
      if (this.activeZones.size == 0) {
         return;
      }
      ShapeDrawer sd = ctx.getShapeDrawer();
      if (sd == null) {
         return;
      }

      for (int i = 0; i < this.activeZones.size; i++) {
         Zone z = this.activeZones.get(i);
         float p = MathUtils.clamp(z.elapsed / z.duration, 0.0F, 1.0F);
         float fadeIn = MathUtils.clamp(z.elapsed / 0.10F, 0.0F, 1.0F);
         float fadeOut = z.elapsed > z.duration ? MathUtils.clamp(1.0F - (z.elapsed - z.duration) / 0.14F, 0.0F, 1.0F) : 1.0F;
         float pulse = 0.80F + 0.20F * MathUtils.sin(z.elapsed * 18.0F);
         float alpha = fadeIn * fadeOut;

         if (z.shape == SHAPE_RADIAL) {
            // 1. Soft feathered crimson floor aura (fades smoothly to 0% alpha at outer rim — zero harsh slab)
            this.tmpInner.set(0.84F, 0.10F, 0.16F, 0.24F * alpha);
            this.tmpOuter.set(0.92F, 0.14F, 0.14F, 0.0F);
            sd.drawFilledEllipse(z.x, z.y, z.width, z.height, 0.0F, this.tmpInner.toFloatBits(), this.tmpOuter.toFloatBits());

            // 2. Expanding inner detonation energy wave (0% -> 100% right at impact)
            float fillRx = z.width * (0.14F + 0.86F * p);
            float fillRy = z.height * (0.14F + 0.86F * p);
            this.tmpInner.set(1.0F, 0.26F, 0.18F, (0.26F + 0.22F * p) * alpha);
            this.tmpOuter.set(1.0F, 0.42F, 0.22F, 0.0F);
            sd.drawFilledEllipse(z.x, z.y, fillRx, fillRy, 0.0F, this.tmpInner.toFloatBits(), this.tmpOuter.toFloatBits());

            // 3. Delicate glowing crimson boundary & expanding charge rings on ground plane
            this.tmpLineA.set(1.0F, 0.28F, 0.22F, 0.56F * alpha * pulse);
            drawEllipseRing(sd, z.x, z.y, z.width, z.height, 0.024F, this.tmpLineA);

            this.tmpLineB.set(1.0F, 0.54F, 0.36F, (0.50F + 0.32F * p) * alpha);
            drawEllipseRing(sd, z.x, z.y, fillRx, fillRy, 0.028F, this.tmpLineB);

            // 4. Subtle rising energy motes along the danger radius
            for (int m = 0; m < 5; m++) {
               float frac = ((float)m - 2.0F) * 0.38F;
               float mx = z.x + z.width * frac;
               float motePhase = (z.elapsed * 2.2F + m * 0.27F) % 1.0F;
               float my = z.y + 0.04F + motePhase * 0.48F;
               float moteAlpha = (1.0F - motePhase) * 0.65F * alpha;
               this.tmpInner.set(1.0F, 0.58F, 0.34F, moteAlpha);
               this.tmpOuter.set(1.0F, 0.26F, 0.16F, 0.0F);
               sd.drawFilledEllipse(mx, my, 0.09F, 0.09F, 0.0F, this.tmpInner.toFloatBits(), this.tmpOuter.toFloatBits());
            }
         } else {
            // Directional Push / Charge Wave: sleek low-profile ground energy stream (zero boxes!)
            float cy = z.y + 0.07F;
            float cxFull = z.x + z.dirX * (z.width * 0.5F);

            // 1. Soft feathered crimson ground stream
            this.tmpInner.set(0.86F, 0.12F, 0.16F, 0.26F * alpha);
            this.tmpOuter.set(0.95F, 0.16F, 0.14F, 0.0F);
            sd.drawFilledEllipse(cxFull, cy, z.width * 0.52F, z.height * 1.15F, 0.0F, this.tmpInner.toFloatBits(), this.tmpOuter.toFloatBits());

            // 2. Racing energy core surging outward from the boss (0% -> 100%)
            float fillW = z.width * (0.14F + 0.86F * p);
            float cxWave = z.x + z.dirX * (fillW * 0.5F);
            this.tmpInner.set(1.0F, 0.32F, 0.20F, (0.32F + 0.24F * p) * alpha);
            this.tmpOuter.set(1.0F, 0.50F, 0.28F, 0.0F);
            sd.drawFilledEllipse(cxWave, cy, fillW * 0.5F, z.height * 0.82F, 0.0F, this.tmpInner.toFloatBits(), this.tmpOuter.toFloatBits());

            // 3. Tapered glowing ground horizon streak (fades softly at start & tip)
            float xStart = z.x;
            float xMid = z.x + z.dirX * (fillW * 0.72F);
            float xEnd = z.x + z.dirX * z.width;
            this.tmpLineA.set(1.0F, 0.44F, 0.26F, 0.0F);
            this.tmpLineB.set(1.0F, 0.56F, 0.34F, 0.72F * alpha * pulse);
            sd.drawLine(xStart, cy, xMid, cy, 0.030F, false, this.tmpLineA.toFloatBits(), this.tmpLineB.toFloatBits());
            sd.drawLine(xMid, cy, xEnd, cy, 0.026F, false, this.tmpLineB.toFloatBits(), this.tmpLineA.toFloatBits());

            // 4. Three sleek gliding directional wind chevrons low along the floor
            float arrowY = cy + 0.12F;
            for (int c = 0; c < 3; c++) {
               float wavePos = (p * 1.15F + c * 0.33F) % 1.0F;
               float ax = z.x + z.dirX * (z.width * (0.14F + wavePos * 0.78F));
               float env = MathUtils.sin(wavePos * MathUtils.PI);
               this.tmpLineA.set(1.0F, 0.74F, 0.48F, 0.78F * env * alpha);
               this.tmpLineB.set(1.0F, 0.30F, 0.20F, 0.12F * env * alpha);
               float tipCol = this.tmpLineA.toFloatBits();
               float tailCol = this.tmpLineB.toFloatBits();
               sd.drawLine(ax - z.dirX * 0.24F, arrowY + 0.16F, ax, arrowY, 0.028F, false, tailCol, tipCol);
               sd.drawLine(ax - z.dirX * 0.24F, arrowY - 0.16F, ax, arrowY, 0.028F, false, tailCol, tipCol);
            }
         }
      }
      sd.setColor(Color.WHITE);
   }
}
