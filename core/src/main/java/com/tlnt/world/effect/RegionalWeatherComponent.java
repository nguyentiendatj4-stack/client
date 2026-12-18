package com.tlnt.world.effect;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.tlnt.core.Settings;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.engine.physics.Entity;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.thirdparty.shapedrawer.ShapeDrawer;
import com.tlnt.world.entity.decoration.LglvTerrainComponent;
import com.tlnt.world.entity.decoration.WorldMapEntity;

/**
 * Regional weather and atmospheric lighting layer for every Linh Giới Lạc Việt biome:
 * <ul>
 *   <li>{@code frost_peaks}: drifting multi-depth snow &amp; cool arctic haze</li>
 *   <li>{@code bamboo_forest}: fluttering bamboo leaves &amp; glowing golden-lime fireflies</li>
 *   <li>{@code sunlit_village}: warm golden sunbeam shafts &amp; floating sunlit pollen motes</li>
 *   <li>{@code thunder_altar}: slanted silver storm rain &amp; periodic distant sky lightning flashes</li>
 *   <li>{@code lotus_marsh}: floating pink lotus petals &amp; glowing jade marsh wisps</li>
 *   <li>{@code spirit_woods}: rising violet-cyan spirit wisps</li>
 *   <li>{@code east_sea}: coastal sunlit shimmer &amp; drifting sea-spray sparkles</li>
 *   <li>{@code highland_stone}: wind-swept amber highland dust motes</li>
 *   <li>{@code ancient_tower} (Map 41): golden temple shafts &amp; rising Dong Son incense embers</li>
 * </ul>
 */
public final class RegionalWeatherComponent extends BaseComponent {

   private static final int MAX_PARTICLES = 76;

   private final WorldMapEntity mapEntity;
   private final float[] u = new float[MAX_PARTICLES];
   private final float[] v = new float[MAX_PARTICLES];
   private final float[] speedX = new float[MAX_PARTICLES];
   private final float[] speedY = new float[MAX_PARTICLES];
   private final float[] size = new float[MAX_PARTICLES];
   private final float[] phase = new float[MAX_PARTICLES];
   private final float[] depth = new float[MAX_PARTICLES];
   private final int[] kind = new int[MAX_PARTICLES];

   private String activeBiome = "";
   private int activeCount = 0;
   private float time = 0.0F;
   private float lightningTimer = 5.0F;
   private float lightningFlash = 0.0F;
   private float lightningBoltU = 0.5F;

   private final Color tmp = new Color();

   public RegionalWeatherComponent(Entity entity, WorldMapEntity mapEntity) {
      super(entity);
      this.mapEntity = mapEntity;
      this.setRenderOrder(9_500_000.0F);
   }

   public void reset() {
      this.activeBiome = "";
      this.activeCount = 0;
      this.lightningFlash = 0.0F;
   }

   private void initForBiome(String biome) {
      this.activeBiome = biome;
      this.lightningTimer = MathUtils.random(3.5F, 6.5F);
      this.lightningFlash = 0.0F;

      if ("frost_peaks".equals(biome)) {
         this.activeCount = 64;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.45F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = MathUtils.random(-0.045F, -0.015F) * d;
            this.speedY[i] = -MathUtils.random(0.08F, 0.16F) * d;
            this.size[i] = MathUtils.random(0.025F, 0.055F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = 0;
         }
      } else if ("bamboo_forest".equals(biome)) {
         this.activeCount = 52;
         for (int i = 0; i < this.activeCount; i++) {
            boolean firefly = i >= 26;
            float d = MathUtils.random(0.55F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.kind[i] = firefly ? 1 : 0;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            if (firefly) {
               this.speedX[i] = MathUtils.random(-0.02F, 0.02F);
               this.speedY[i] = MathUtils.random(0.012F, 0.032F);
               this.size[i] = MathUtils.random(0.030F, 0.055F);
            } else {
               this.speedX[i] = MathUtils.random(-0.075F, -0.035F) * d;
               this.speedY[i] = -MathUtils.random(0.045F, 0.090F) * d;
               this.size[i] = MathUtils.random(0.075F, 0.125F) * d;
            }
         }
      } else if ("thunder_altar".equals(biome)) {
         this.activeCount = 74;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.55F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = -0.26F * d;
            this.speedY[i] = -MathUtils.random(0.85F, 1.25F) * d;
            this.size[i] = MathUtils.random(0.24F, 0.42F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = 0;
         }
      } else if ("lotus_marsh".equals(biome)) {
         this.activeCount = 48;
         for (int i = 0; i < this.activeCount; i++) {
            boolean mistWisp = i >= 30;
            float d = MathUtils.random(0.5F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.kind[i] = mistWisp ? 1 : 0;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            if (mistWisp) {
               this.speedX[i] = MathUtils.random(0.01F, 0.03F);
               this.speedY[i] = MathUtils.random(0.015F, 0.035F);
               this.size[i] = MathUtils.random(0.04F, 0.075F);
            } else {
               this.speedX[i] = MathUtils.random(-0.045F, -0.018F) * d;
               this.speedY[i] = -MathUtils.random(0.038F, 0.075F) * d;
               this.size[i] = MathUtils.random(0.055F, 0.095F) * d;
            }
         }
      } else if ("spirit_woods".equals(biome)) {
         this.activeCount = 42;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.5F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = MathUtils.random(-0.018F, 0.018F);
            this.speedY[i] = MathUtils.random(0.030F, 0.068F) * d;
            this.size[i] = MathUtils.random(0.035F, 0.070F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = i % 2;
         }
      } else if ("east_sea".equals(biome)) {
         this.activeCount = 42;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.5F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = MathUtils.random(0.035F, 0.085F) * d;
            this.speedY[i] = MathUtils.random(-0.015F, 0.025F);
            this.size[i] = MathUtils.random(0.024F, 0.052F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = i % 2;
         }
      } else if ("highland_stone".equals(biome)) {
         this.activeCount = 42;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.5F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = MathUtils.random(-0.11F, -0.05F) * d;
            this.speedY[i] = MathUtils.random(-0.025F, 0.015F);
            this.size[i] = MathUtils.random(0.028F, 0.058F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = 0;
         }
      } else if ("ancient_tower".equals(biome)) {
         this.activeCount = 56;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.5F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = MathUtils.random(-0.015F, 0.015F);
            this.speedY[i] = MathUtils.random(0.045F, 0.105F) * d;
            this.size[i] = MathUtils.random(0.026F, 0.060F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = (i % 4 == 0) ? 1 : 0; // 0=gold incense ember, 1=jade rune spark
         }
      } else {
         // sunlit_village default
         this.activeCount = 34;
         for (int i = 0; i < this.activeCount; i++) {
            float d = MathUtils.random(0.5F, 1.0F);
            this.u[i] = MathUtils.random();
            this.v[i] = MathUtils.random();
            this.depth[i] = d;
            this.speedX[i] = MathUtils.random(0.012F, 0.032F) * d;
            this.speedY[i] = MathUtils.random(-0.014F, 0.016F);
            this.size[i] = MathUtils.random(0.025F, 0.052F) * d;
            this.phase[i] = MathUtils.random(0.0F, MathUtils.PI2);
            this.kind[i] = 0;
         }
      }
   }

   @Override
   public final void render(RenderContext ctx) {
      if (Settings.hideEffects) {
         return;
      }
      int mapId = this.mapEntity.getId();
      if (mapId <= 0) {
         return;
      }
      String biome = LglvTerrainComponent.biomeForMap(mapId);
      if (!biome.equals(this.activeBiome)) {
         initForBiome(biome);
      }

      float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05F);
      this.time += dt;

      OrthographicCamera cam = ctx.getCurrentCamera() != null ? ctx.getCurrentCamera() : ctx.getWorldCamera();
      float halfW = cam.viewportWidth * cam.zoom * 0.5F;
      float halfH = cam.viewportHeight * cam.zoom * 0.5F;
      float viewLeft = cam.position.x - halfW;
      float viewBottom = cam.position.y - halfH;
      float viewW = halfW * 2.0F;
      float viewH = halfH * 2.0F;

      Batch batch = ctx.getBatch();
      ShapeDrawer sd = ctx.getShapeDrawer();

      int count = Settings.shouldThrottleOtherPlayerFx() ? Math.max(12, this.activeCount / 2) : this.activeCount;

      // Update particle normalized coords
      for (int i = 0; i < count; i++) {
         this.u[i] = wrap01(this.u[i] + this.speedX[i] * dt);
         this.v[i] = wrap01(this.v[i] + this.speedY[i] * dt);
      }

      // 1) Atmospheric regional tint & light shafts
      drawRegionalLighting(batch, sd, biome, viewLeft, viewBottom, viewW, viewH, dt);

      // 2) Regional weather particles
      if ("frost_peaks".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         for (int i = 0; i < count; i++) {
            float sway = MathUtils.sin(this.time * 1.8F + this.phase[i]) * 0.015F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.035F * this.depth[i] + sway) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.025F * this.depth[i]) * viewH;
            float r = this.size[i];
            this.tmp.set(0.85F, 0.94F, 1.0F, 0.25F * this.depth[i]);
            sd.drawFilledCircle(px, py, r * 2.0F, this.tmp);
            this.tmp.set(0.97F, 0.99F, 1.0F, 0.85F * this.depth[i]);
            sd.drawFilledCircle(px, py, r, this.tmp);
         }
      } else if ("thunder_altar".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         for (int i = 0; i < count; i++) {
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.04F * this.depth[i]) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.03F * this.depth[i]) * viewH;
            float len = this.size[i];
            this.tmp.set(0.75F, 0.86F, 1.0F, 0.42F * this.depth[i]);
            sd.setColor(this.tmp);
            sd.drawLine(px, py, px - len * 0.28F, py - len, 0.018F * this.depth[i]);
         }
      } else if ("bamboo_forest".equals(biome)) {
         // Falling bamboo leaves (alpha) + glowing fireflies (additive)
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         for (int i = 0; i < count; i++) {
            if (this.kind[i] != 0) continue;
            float flutter = MathUtils.sin(this.time * 2.6F + this.phase[i]) * 0.016F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.04F * this.depth[i] + flutter) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.025F * this.depth[i]) * viewH;
            float s = this.size[i];
            float rot = this.time * 1.4F + this.phase[i];
            this.tmp.set(0.32F, 0.72F, 0.28F, 0.82F * this.depth[i]);
            float cBits = this.tmp.toFloatBits();
            sd.drawFilledEllipse(px, py, s, s * 0.30F, rot, cBits, cBits);
         }
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int i = 0; i < count; i++) {
            if (this.kind[i] != 1) continue;
            float drift = MathUtils.sin(this.time * 1.5F + this.phase[i]) * 0.022F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.03F * this.depth[i] + drift) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i]) * viewH;
            float pulse = 0.35F + 0.65F * (0.5F + 0.5F * MathUtils.sin(this.time * 3.4F + this.phase[i]));
            float r = this.size[i];
            this.tmp.set(0.78F, 1.0F, 0.32F, 0.30F * pulse);
            sd.drawFilledCircle(px, py, r * 2.8F, this.tmp);
            this.tmp.set(1.0F, 1.0F, 0.75F, 0.88F * pulse);
            sd.drawFilledCircle(px, py, r * 0.8F, this.tmp);
         }
      } else if ("lotus_marsh".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         for (int i = 0; i < count; i++) {
            if (this.kind[i] != 0) continue;
            float flutter = MathUtils.sin(this.time * 2.2F + this.phase[i]) * 0.018F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.035F * this.depth[i] + flutter) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i]) * viewH;
            float s = this.size[i];
            this.tmp.set(1.0F, 0.72F, 0.84F, 0.82F * this.depth[i]);
            float cBits = this.tmp.toFloatBits();
            sd.drawFilledEllipse(px, py, s, s * 0.48F, this.time * 1.1F + this.phase[i], cBits, cBits);
         }
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int i = 0; i < count; i++) {
            if (this.kind[i] != 1) continue;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.025F) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F) * viewH;
            float pulse = 0.45F + 0.55F * MathUtils.sin(this.time * 2.4F + this.phase[i]);
            this.tmp.set(0.35F, 0.95F, 0.82F, 0.28F * pulse);
            sd.drawFilledCircle(px, py, this.size[i] * 2.4F, this.tmp);
         }
      } else if ("spirit_woods".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int i = 0; i < count; i++) {
            float sway = MathUtils.sin(this.time * 1.9F + this.phase[i]) * 0.018F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.03F * this.depth[i] + sway) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i]) * viewH;
            float pulse = 0.40F + 0.60F * (0.5F + 0.5F * MathUtils.sin(this.time * 3.0F + this.phase[i]));
            float r = this.size[i];
            if (this.kind[i] == 0) {
               this.tmp.set(0.42F, 0.88F, 1.0F, 0.30F * pulse);
            } else {
               this.tmp.set(0.75F, 0.45F, 1.0F, 0.30F * pulse);
            }
            sd.drawFilledCircle(px, py, r * 2.8F, this.tmp);
            this.tmp.set(0.95F, 0.98F, 1.0F, 0.85F * pulse);
            sd.drawFilledCircle(px, py, r * 0.75F, this.tmp);
         }
      } else if ("ancient_tower".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int i = 0; i < count; i++) {
            float sway = MathUtils.sin(this.time * 2.2F + this.phase[i]) * 0.016F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.032F * this.depth[i] + sway) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i]) * viewH;
            float pulse = 0.45F + 0.55F * (0.5F + 0.5F * MathUtils.sin(this.time * 4.2F + this.phase[i]));
            float r = this.size[i];
            if (this.kind[i] == 0) {
               this.tmp.set(1.0F, 0.62F, 0.16F, 0.34F * pulse);
               sd.drawFilledCircle(px, py, r * 2.8F, this.tmp);
               this.tmp.set(1.0F, 0.95F, 0.72F, 0.92F * pulse);
               sd.drawFilledCircle(px, py, r * 0.8F, this.tmp);
            } else {
               this.tmp.set(0.32F, 0.96F, 0.78F, 0.32F * pulse);
               sd.drawFilledCircle(px, py, r * 2.6F, this.tmp);
               this.tmp.set(0.90F, 1.0F, 0.96F, 0.88F * pulse);
               sd.drawFilledCircle(px, py, r * 0.75F, this.tmp);
            }
         }
      } else if ("east_sea".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int i = 0; i < count; i++) {
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.03F * this.depth[i]) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i]) * viewH;
            float glint = 0.25F + 0.75F * (0.5F + 0.5F * MathUtils.sin(this.time * 4.5F + this.phase[i]));
            float r = this.size[i];
            this.tmp.set(0.75F, 0.95F, 1.0F, 0.32F * glint);
            sd.drawFilledCircle(px, py, r * 2.2F, this.tmp);
            this.tmp.set(1.0F, 1.0F, 0.95F, 0.78F * glint);
            sd.drawFilledCircle(px, py, r * 0.7F, this.tmp);
         }
      } else if ("highland_stone".equals(biome)) {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         for (int i = 0; i < count; i++) {
            float sway = MathUtils.sin(this.time * 2.0F + this.phase[i]) * 0.012F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.04F * this.depth[i]) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i] + sway) * viewH;
            float r = this.size[i];
            this.tmp.set(0.96F, 0.82F, 0.54F, 0.50F * this.depth[i]);
            sd.drawFilledCircle(px, py, r, this.tmp);
         }
      } else {
         // sunlit_village golden pollen motes
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int i = 0; i < count; i++) {
            float bob = MathUtils.sin(this.time * 1.6F + this.phase[i]) * 0.015F;
            float px = viewLeft + wrap01(this.u[i] - cam.position.x * 0.025F * this.depth[i]) * viewW;
            float py = viewBottom + wrap01(this.v[i] - cam.position.y * 0.02F * this.depth[i] + bob) * viewH;
            float glow = 0.35F + 0.65F * (0.5F + 0.5F * MathUtils.sin(this.time * 2.8F + this.phase[i]));
            float r = this.size[i];
            this.tmp.set(1.0F, 0.88F, 0.45F, 0.28F * glow);
            sd.drawFilledCircle(px, py, r * 2.4F, this.tmp);
            this.tmp.set(1.0F, 0.98F, 0.82F, 0.72F * glow);
            sd.drawFilledCircle(px, py, r * 0.75F, this.tmp);
         }
      }

      batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
      batch.setColor(Color.WHITE);
      sd.setColor(Color.WHITE);
   }

   private void drawRegionalLighting(
      Batch batch, ShapeDrawer sd, String biome, float viewLeft, float viewBottom, float viewW, float viewH, float dt
   ) {
      if ("sunlit_village".equals(biome) || "east_sea".equals(biome)) {
         // Warm subtle golden sunbeam shafts
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         float baseAlpha = "sunlit_village".equals(biome) ? 0.055F : 0.040F;
         for (int s = 0; s < 3; s++) {
            float sway = MathUtils.sin(this.time * 0.35F + s * 2.1F) * 0.04F;
            float topX = viewLeft + (0.20F + s * 0.28F + sway) * viewW;
            float botX = topX + viewW * 0.16F;
            float pulse = 0.75F + 0.25F * MathUtils.sin(this.time * 0.8F + s * 1.7F);
            this.tmp.set(1.0F, 0.92F, 0.62F, baseAlpha * pulse);
            sd.setColor(this.tmp);
            sd.drawLine(topX, viewBottom + viewH, botX, viewBottom, viewW * 0.085F);
         }
      } else if ("ancient_tower".equals(biome)) {
         // Sacred golden temple sanctuary rays streaming down from pagoda roof
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
         for (int s = 0; s < 3; s++) {
            float topX = viewLeft + (0.22F + s * 0.28F) * viewW;
            float pulse = 0.70F + 0.30F * MathUtils.sin(this.time * 1.1F + s * 2.2F);
            this.tmp.set(1.0F, 0.78F, 0.32F, 0.065F * pulse);
            sd.setColor(this.tmp);
            sd.drawLine(topX, viewBottom + viewH, topX + (s - 1) * viewW * 0.06F, viewBottom, viewW * 0.095F);
         }
      } else if ("frost_peaks".equals(biome)) {
         // Cool arctic ambient glaze
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         this.tmp.set(0.65F, 0.84F, 1.0F, 0.06F);
         sd.drawFilledRectangle(viewLeft, viewBottom, viewW, viewH, this.tmp);
      } else if ("thunder_altar".equals(biome)) {
         // Stormy dusk tint + periodic distant sky lightning bolt & flash
         this.lightningTimer -= dt;
         if (this.lightningTimer <= 0.0F) {
            this.lightningTimer = MathUtils.random(4.2F, 8.5F);
            this.lightningFlash = 0.42F;
            this.lightningBoltU = MathUtils.random(0.18F, 0.82F);
         }
         if (this.lightningFlash > 0.0F) {
            this.lightningFlash = Math.max(0.0F, this.lightningFlash - dt * 1.85F);
         }

         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         this.tmp.set(0.10F, 0.14F, 0.24F, 0.11F);
         sd.drawFilledRectangle(viewLeft, viewBottom, viewW, viewH, this.tmp);

         if (this.lightningFlash > 0.01F) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            float f = this.lightningFlash;
            // Subtle full-screen storm illumination
            this.tmp.set(0.75F, 0.86F, 1.0F, f * 0.42F);
            sd.drawFilledRectangle(viewLeft, viewBottom, viewW, viewH, this.tmp);

            // Distant jagged lightning bolt silhouette in upper sky
            if (f > 0.14F) {
               float bx = viewLeft + this.lightningBoltU * viewW;
               float y0 = viewBottom + viewH;
               float y1 = viewBottom + viewH * 0.78F;
               float y2 = viewBottom + viewH * 0.58F;
               float y3 = viewBottom + viewH * 0.36F;
               float x1 = bx - viewW * 0.025F;
               float x2 = bx + viewW * 0.020F;
               float x3 = bx - viewW * 0.012F;
               this.tmp.set(0.60F, 0.82F, 1.0F, f * 0.85F);
               sd.setColor(this.tmp);
               sd.drawLine(bx, y0, x1, y1, 0.16F);
               sd.drawLine(x1, y1, x2, y2, 0.13F);
               sd.drawLine(x2, y2, x3, y3, 0.09F);
               this.tmp.set(1.0F, 1.0F, 1.0F, Math.min(1.0F, f * 1.9F));
               sd.setColor(this.tmp);
               sd.drawLine(bx, y0, x1, y1, 0.055F);
               sd.drawLine(x1, y1, x2, y2, 0.045F);
               sd.drawLine(x2, y2, x3, y3, 0.032F);
            }
         }
      }
   }

   private static float wrap01(float val) {
      val %= 1.0F;
      return val < 0.0F ? val + 1.0F : val;
   }
}
