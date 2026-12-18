package com.tlnt.core.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;
import com.tlnt.core.GameState;
import com.tlnt.util.GameUtils;

public final class EncryptedTextureAtlas extends TextureAtlas {

   /** Pre-decoded CPU Pixmaps ready for near-instant GL upload (zero disk I/O or AES on render thread). */
   public static final class PreparedAtlas {
      public final TextureAtlas.TextureAtlasData data;
      public final Pixmap[] pagePixmaps;
      public final boolean missingKey;

      PreparedAtlas(TextureAtlas.TextureAtlasData data, Pixmap[] pagePixmaps, boolean missingKey) {
         this.data = data;
         this.pagePixmaps = pagePixmaps;
         this.missingKey = missingKey;
      }

      public void disposePixmaps() {
         if (this.pagePixmaps != null) {
            for (int i = 0; i < this.pagePixmaps.length; i++) {
               if (this.pagePixmaps[i] != null) {
                  try {
                     this.pagePixmaps[i].dispose();
                  } catch (Throwable ignored) {
                  }
                  this.pagePixmaps[i] = null;
               }
            }
         }
      }
   }

   public EncryptedTextureAtlas(FileHandle atlasFile) {
      super(atlasFile, atlasFile.parent());
   }

   private EncryptedTextureAtlas(TextureAtlas.TextureAtlasData preloadedData) {
      super();
      this.load(preloadedData);
   }

   /**
    * Background-thread safe: parses {@code .atlas}, reads PNG bytes, decrypts AES-128-CBC, and decodes
    * CPU {@link Pixmap}s without touching OpenGL — eliminates 30-120 ms render-thread hitches on map load / spawns.
    */
   public static PreparedAtlas prepareDataAsync(FileHandle atlasFile, byte[] key) {
      TextureAtlas.TextureAtlasData data = new TextureAtlas.TextureAtlasData(atlasFile, atlasFile.parent(), false);
      Array<TextureAtlas.TextureAtlasData.Page> pages = data.getPages();
      Pixmap[] pixmaps = new Pixmap[pages.size];
      boolean missingKey = false;
      for (int i = 0; i < pages.size; i++) {
         TextureAtlas.TextureAtlasData.Page page = pages.get(i);
         try {
            byte[] fileBytes = page.textureFile.readBytes();
            Pixmap pm = GameUtils.decodeEncryptedPixmap(fileBytes, key);
            if (pm != null) {
               pixmaps[i] = pm;
            } else if (key == null) {
               missingKey = true;
            } else {
               Gdx.app.error("EncryptedTextureAtlas", "Sai khoa giai ma " + page.textureFile.path());
            }
         } catch (Throwable e) {
            Gdx.app.error("EncryptedTextureAtlas", "Loi doc/giai ma " + page.textureFile.path() + ": " + e);
         }
      }
      return new PreparedAtlas(data, pixmaps, missingKey);
   }

   /** Render (GL) thread only: uploads pre-decoded {@link Pixmap}s to GPU textures and frees all CPU Pixmaps immediately. */
   public static EncryptedTextureAtlas fromPrepared(PreparedAtlas prepared) {
      try {
         Array<TextureAtlas.TextureAtlasData.Page> pages = prepared.data.getPages();
         for (int i = 0; i < pages.size; i++) {
            TextureAtlas.TextureAtlasData.Page page = pages.get(i);
            Pixmap pm = prepared.pagePixmaps[i];
            if (pm != null) {
               try {
                  page.texture = new Texture(pm, page.format, page.useMipMaps);
               } finally {
                  pm.dispose();
                  prepared.pagePixmaps[i] = null;
               }
            } else {
               page.texture = createPlaceholderTexture();
            }
         }
         return new EncryptedTextureAtlas(prepared.data);
      } finally {
         prepared.disposePixmaps();
      }
   }

   public static Texture loadEncryptedTexture(FileHandle file, Pixmap.Format format, boolean useMipMaps, byte[] key) {
      byte[] fileBytes = null;
      Pixmap pixmap = null;
      try {
         fileBytes = file.readBytes();
         pixmap = GameUtils.decodeEncryptedPixmap(fileBytes, key);
         if (pixmap != null) {
            return new Texture(pixmap, format, useMipMaps);
         }
         if (key == null) {
            Gdx.app.error("EncryptedTextureAtlas", "Khong giai ma duoc " + file.path() + " (chua co khoa opcode 59)");
         } else {
            Gdx.app.error("EncryptedTextureAtlas", "Sai khoa giai ma " + file.path());
         }
         return createPlaceholderTexture();
      } catch (Throwable e) {
         Gdx.app.error("EncryptedTextureAtlas", "Loi tai texture " + file.path() + ": " + e);
         return createPlaceholderTexture();
      } finally {
         if (pixmap != null) {
            pixmap.dispose();
         }
      }
   }

   /** Private transparent 1x1 texture for this atlas (the atlas can be disposed without affecting anything else). */
   private static Texture createPlaceholderTexture() {
      Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
      Texture texture = new Texture(pixmap);
      pixmap.dispose();
      return texture;
   }

   @Override
   public final void load(TextureAtlas.TextureAtlasData data) {
      this.getTextures().ensureCapacity(data.getPages().size);
      Array.ArrayIterator it = data.getPages().iterator();

      while (it.hasNext()) {
         TextureAtlas.TextureAtlasData.Page page;
         if ((page = (TextureAtlas.TextureAtlasData.Page)it.next()).texture == null) {
            page.texture = loadEncryptedTexture(page.textureFile, page.format, page.useMipMaps, GameState.atlasDecryptKey);
         }

         int tw = page.texture.getWidth();
         int th = page.texture.getHeight();
         boolean isPot = tw > 0 && th > 0 && (tw & (tw - 1)) == 0 && (th & (th - 1)) == 0;
         Texture.TextureFilter minF = (!isPot && page.minFilter.isMipMap()) ? Texture.TextureFilter.Linear : page.minFilter;
         Texture.TextureWrap uW = isPot ? page.uWrap : Texture.TextureWrap.ClampToEdge;
         Texture.TextureWrap vW = isPot ? page.vWrap : Texture.TextureWrap.ClampToEdge;
         page.texture.setFilter(minF, page.magFilter);
         page.texture.setWrap(uW, vW);
         this.getTextures().add(page.texture);
      }

      this.getRegions().ensureCapacity(data.getRegions().size);

      for (TextureAtlas.TextureAtlasData.Region region : data.getRegions()) {
         TextureAtlas.AtlasRegion atlasRegion;
         (atlasRegion = new TextureAtlas.AtlasRegion(
               region.page.texture, region.left, region.top, region.rotate ? region.height : region.width, region.rotate ? region.width : region.height
            ))
            .index = region.index;
         atlasRegion.name = region.name;
         atlasRegion.offsetX = region.offsetX;
         atlasRegion.offsetY = region.offsetY;
         atlasRegion.originalHeight = region.originalHeight;
         atlasRegion.originalWidth = region.originalWidth;
         atlasRegion.rotate = region.rotate;
         atlasRegion.degrees = region.degrees;
         atlasRegion.names = region.names;
         atlasRegion.values = region.values;
         if (region.flip) {
            atlasRegion.flip(false, true);
         }

         this.getRegions().add(atlasRegion);
      }
   }

}
