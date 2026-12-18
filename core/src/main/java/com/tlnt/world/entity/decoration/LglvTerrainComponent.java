package com.tlnt.world.entity.decoration;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.engine.physics.Entity;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;

/**
 * Native Linh Giới Lạc Việt (LGLV) collider-driven terrain renderer.
 *
 * <p>Renders solid ground cliffs ({@code maps/<biome>/cliff.png}), overhanging grass lips
 * ({@code maps/<biome>/grass_top.png}), and sculpted floating one-way ledges
 * ({@code maps/<biome>/ledge_left/mid/right.png}) directly from the map's live Box2D colliders.
 * Guarantees 100% pixel alignment with physics and zero vertical panel seams across all maps.</p>
 */
public final class LglvTerrainComponent extends BaseComponent {

   public static final class TerrainBlock {
      public final float x;
      public final float y;
      public final float w;
      public final float h;
      public final boolean oneWay;

      public TerrainBlock(float x, float y, float w, float h, boolean oneWay) {
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
         this.oneWay = oneWay;
      }
   }

   private final WorldMapEntity mapEntity;
   private final boolean frontPass; // false = solid cliffs behind buildings; true = grass lips + upper ledges in front
   private final Array<TerrainBlock> blocks;

   private String currentBiome;
   private TextureAsset cliffTex;
   private TextureAsset grassTopTex;
   private TextureAsset ledgeLeftTex;
   private TextureAsset ledgeMidTex;
   private TextureAsset ledgeRightTex;

   public LglvTerrainComponent(Entity entity, WorldMapEntity mapEntity, Array<TerrainBlock> sharedBlocks, boolean frontPass) {
      super(entity);
      this.mapEntity = mapEntity;
      this.blocks = sharedBlocks;
      this.frontPass = frontPass;
      this.setRenderOrder(frontPass ? 1_001_000.0F : 999_000.0F);
   }

   public static String biomeForMap(int mapId) {
      if (mapId == 6 || mapId == 7 || mapId == 8 || mapId == 26 || mapId == 27 || mapId == 28) {
         return "bamboo_forest";
      }
      if (mapId == 9 || mapId == 10 || mapId == 11) {
         return "lotus_marsh";
      }
      if (mapId == 12 || mapId == 13 || mapId == 14 || mapId == 22) {
         return "highland_stone";
      }
      if (mapId == 15 || mapId == 16 || mapId == 17) {
         return "frost_peaks";
      }
      if (mapId == 18 || mapId == 19 || mapId == 20) {
         return "east_sea";
      }
      if (mapId == 25 || mapId == 29 || mapId == 30) {
         return "spirit_woods";
      }
      if (mapId >= 31 && mapId <= 40) {
         return "thunder_altar";
      }
      if (mapId == 41) {
         return "ancient_tower";
      }
      return "sunlit_village";
   }

   private void ensureBiomeAssets() {
      String biome = biomeForMap(this.mapEntity.getId());
      if (!biome.equals(this.currentBiome)) {
         this.currentBiome = biome;
         String prefix = "maps/" + biome + "/";
         this.cliffTex      = TextureAsset.obtain(prefix + "cliff");
         this.grassTopTex   = TextureAsset.obtain(prefix + "grass_top");
         this.ledgeLeftTex  = TextureAsset.obtain(prefix + "ledge_left");
         this.ledgeMidTex   = TextureAsset.obtain(prefix + "ledge_mid");
         this.ledgeRightTex = TextureAsset.obtain(prefix + "ledge_right");
      }
   }

   @Override
   public final void render(RenderContext ctx) {
      if (this.blocks.size == 0) {
         return;
      }
      ensureBiomeAssets();

      OrthographicCamera cam = ctx.getCurrentCamera() != null ? ctx.getCurrentCamera() : ctx.getWorldCamera();
      float halfW = cam.viewportWidth * cam.zoom * 0.5F;
      float halfH = cam.viewportHeight * cam.zoom * 0.5F;
      float viewLeft   = (cam.position.x - halfW) * 100.0F - 120.0F;
      float viewRight  = (cam.position.x + halfW) * 100.0F + 120.0F;
      float viewBottom = (cam.position.y - halfH) * 100.0F - 200.0F;
      float viewTop    = (cam.position.y + halfH) * 100.0F + 200.0F;

      Batch batch = ctx.getBatch();
      float mapW = this.mapEntity.getMapWidth();
      float mapH = this.mapEntity.getMapHeight();

      if (!this.frontPass) {
         TextureRegion cliffReg = this.cliffTex != null ? this.cliffTex.getRegion() : null;
         if (cliffReg == null) {
            return;
         }
         Texture tex = cliffReg.getTexture();
         // OpenGL ES 2.0 (iOS/Android) renders NPOT textures with GL_REPEAT as solid black — always use ClampToEdge + UV tile chunks!
         if (tex.getUWrap() != Texture.TextureWrap.ClampToEdge || tex.getVWrap() != Texture.TextureWrap.ClampToEdge) {
            tex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
         }
         float tileW = Math.max(64.0F, (float) cliffReg.getRegionWidth());
         float tileH = Math.max(64.0F, (float) cliffReg.getRegionHeight());

         batch.setColor(0.95F, 0.94F, 0.92F, 1.0F);
         for (int i = 0; i < this.blocks.size; i++) {
            TerrainBlock b = this.blocks.get(i);
            if (b.oneWay || b.h <= 8.0F || b.w <= 8.0F) {
               continue;
            }
            if (isBorderWall(b, mapW, mapH)) {
               continue;
            }
            if (b.x + b.w < viewLeft || b.x > viewRight || b.y + b.h < viewBottom || b.y > viewTop) {
               continue;
            }
            float dx0 = Math.max(b.x, viewLeft);
            float dx1 = Math.min(b.x + b.w, viewRight);
            if (dx1 - dx0 <= 0.01F) {
               continue;
            }
            float dy0 = Math.max(b.y, viewBottom);
            float dy1 = Math.min(b.y + b.h, viewTop);
            float curY = dy0;
            while (curY < dy1 - 0.01F) {
               float modY = curY % tileH;
               if (modY < 0.0F) {
                  modY += tileH;
               }
               if (modY >= tileH - 0.01F) {
                  modY = 0.0F;
               }
               float segH = Math.min(dy1 - curY, tileH - modY);
               if (segH <= 0.01F) {
                  break;
               }
               float vBottom = Math.min(1.0F, 1.0F - (modY / tileH));
               float vTop = Math.max(0.0F, 1.0F - ((modY + segH) / tileH));
               float curX = dx0;
               while (curX < dx1 - 0.01F) {
                  float modX = curX % tileW;
                  if (modX < 0.0F) {
                     modX += tileW;
                  }
                  if (modX >= tileW - 0.01F) {
                     modX = 0.0F;
                  }
                  float segW = Math.min(dx1 - curX, tileW - modX);
                  if (segW <= 0.01F) {
                     break;
                  }
                  float u1 = Math.max(0.0F, modX / tileW);
                  float u2 = Math.min(1.0F, (modX + segW) / tileW);
                  batch.draw(tex, curX / 100.0F, curY / 100.0F, segW / 100.0F, segH / 100.0F, u1, vBottom, u2, vTop);
                  curX += segW;
               }
               curY += segH;
            }
         }
         batch.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      } else {
         batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
         batch.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         TextureRegion grassReg = this.grassTopTex != null ? this.grassTopTex.getRegion() : null;
         TextureRegion lLeft  = this.ledgeLeftTex  != null ? this.ledgeLeftTex.getRegion()  : null;
         TextureRegion lMid   = this.ledgeMidTex   != null ? this.ledgeMidTex.getRegion()   : null;
         TextureRegion lRight = this.ledgeRightTex != null ? this.ledgeRightTex.getRegion() : null;

         // 1) Overhanging painterly grass cap along every solid ground top (GLES2-safe ClampToEdge tiling!)
         if (grassReg != null) {
            Texture gTex = grassReg.getTexture();
            if (gTex.getUWrap() != Texture.TextureWrap.ClampToEdge || gTex.getVWrap() != Texture.TextureWrap.ClampToEdge) {
               gTex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            }
            float gTileW = Math.max(64.0F, (float) grassReg.getRegionWidth());
            float capH = 84.0F;
            for (int i = 0; i < this.blocks.size; i++) {
               TerrainBlock b = this.blocks.get(i);
               if (b.oneWay || b.h <= 8.0F || b.w <= 8.0F || isBorderWall(b, mapW, mapH)) {
                  continue;
               }
               if (b.x + b.w < viewLeft || b.x > viewRight) {
                  continue;
               }
               float topY = b.y + b.h;
               if (topY + capH < viewBottom || topY - capH > viewTop) {
                  continue;
               }
               float dx0 = Math.max(b.x, viewLeft);
               float dx1 = Math.min(b.x + b.w, viewRight);
               if (dx1 - dx0 <= 0.01F) {
                  continue;
               }
               // Drape 56% over cliff lip, rise 44% softly behind player's feet
               float drawY = topY - capH * 0.56F;
               float curX = dx0;
               while (curX < dx1 - 0.01F) {
                  float modX = curX % gTileW;
                  if (modX < 0.0F) {
                     modX += gTileW;
                  }
                  if (modX >= gTileW - 0.01F) {
                     modX = 0.0F;
                  }
                  float segW = Math.min(dx1 - curX, gTileW - modX);
                  if (segW <= 0.01F) {
                     break;
                  }
                  float u1 = Math.max(0.0F, modX / gTileW);
                  float u2 = Math.min(1.0F, (modX + segW) / gTileW);
                  batch.draw(gTex, curX / 100.0F, drawY / 100.0F, segW / 100.0F, capH / 100.0F, u1, 1.0F, u2, 0.0F);
                  curX += segW;
               }
            }
         }

         // 2) Sculpted 3-slice mossy-stone & bamboo-deck one-way upper platforms (batched by texture + GLES2-safe ClampToEdge!)
         if (lLeft != null && lMid != null && lRight != null) {
            Texture midTex = lMid.getTexture();
            if (midTex.getUWrap() != Texture.TextureWrap.ClampToEdge || midTex.getVWrap() != Texture.TextureWrap.ClampToEdge) {
               midTex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            }
            float ledgeH = 114.0F;
            float leftW  = 84.0F;
            float rightW = 84.0F;
            float midTileW = Math.max(64.0F, (float) lMid.getRegionWidth());

            // Pass A: all left caps (1 texture bind)
            for (int i = 0; i < this.blocks.size; i++) {
               TerrainBlock b = this.blocks.get(i);
               if ((!b.oneWay && b.h > 8.0F) || b.w <= 12.0F || isBorderWall(b, mapW, mapH)) {
                  continue;
               }
               float topY = b.y + b.h;
               if (b.x + b.w < viewLeft || b.x > viewRight || topY + 40.0F < viewBottom || topY - ledgeH > viewTop) {
                  continue;
               }
               float drawY = topY - ledgeH * 0.86F;
               float capW = b.w <= leftW + rightW ? b.w * 0.5F : leftW;
               batch.draw(lLeft, b.x / 100.0F, drawY / 100.0F, capW / 100.0F, ledgeH / 100.0F);
            }
            // Pass B: all tiled middle spans (1 texture bind, ClampToEdge UV chunks [0..1] for iOS/Android GLES2!)
            for (int i = 0; i < this.blocks.size; i++) {
               TerrainBlock b = this.blocks.get(i);
               if ((!b.oneWay && b.h > 8.0F) || b.w <= leftW + rightW || isBorderWall(b, mapW, mapH)) {
                  continue;
               }
               float topY = b.y + b.h;
               if (b.x + b.w < viewLeft || b.x > viewRight || topY + 40.0F < viewBottom || topY - ledgeH > viewTop) {
                  continue;
               }
               float drawY = topY - ledgeH * 0.86F;
               float midX0 = b.x + leftW;
               float midX1 = b.x + b.w - rightW;
               float curX = midX0;
               while (curX < midX1 - 0.01F) {
                  float segW = Math.min(midX1 - curX, midTileW);
                  if (segW <= 0.01F) {
                     break;
                  }
                  if (curX + segW >= viewLeft && curX <= viewRight) {
                     float u2 = Math.min(1.0F, segW / midTileW);
                     batch.draw(midTex, curX / 100.0F, drawY / 100.0F, segW / 100.0F, ledgeH / 100.0F, 0.0F, 1.0F, u2, 0.0F);
                  }
                  curX += segW;
               }
            }
            // Pass C: all right caps (1 texture bind)
            for (int i = 0; i < this.blocks.size; i++) {
               TerrainBlock b = this.blocks.get(i);
               if ((!b.oneWay && b.h > 8.0F) || b.w <= 12.0F || isBorderWall(b, mapW, mapH)) {
                  continue;
               }
               float topY = b.y + b.h;
               if (b.x + b.w < viewLeft || b.x > viewRight || topY + 40.0F < viewBottom || topY - ledgeH > viewTop) {
                  continue;
               }
               float drawY = topY - ledgeH * 0.86F;
               if (b.w <= leftW + rightW) {
                  float half = b.w * 0.5F;
                  batch.draw(lRight, (b.x + half) / 100.0F, drawY / 100.0F, half / 100.0F, ledgeH / 100.0F);
               } else {
                  batch.draw(lRight, (b.x + b.w - rightW) / 100.0F, drawY / 100.0F, rightW / 100.0F, ledgeH / 100.0F);
               }
            }
         }
      }
   }

   private static boolean isBorderWall(TerrainBlock b, float mapW, float mapH) {
      if (b.w <= 4.0F) {
         return true; // left/right vertical invisible wall
      }
      if (b.h <= 4.0F && (b.y <= 4.0F || (mapH > 100.0F && b.y >= mapH - 12.0F))) {
         return true; // bottom floor safety line or top ceiling line
      }
      if (mapH > 100.0F && b.h >= mapH - 12.0F) {
         return true;
      }
      return mapW > 100.0F && b.w >= mapW - 12.0F && b.h <= 8.0F;
   }
}
