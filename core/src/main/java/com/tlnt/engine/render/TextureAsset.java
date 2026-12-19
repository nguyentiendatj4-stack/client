package com.tlnt.engine.render;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectMap;
import com.tlnt.core.GameState;
import com.tlnt.core.TaskScheduler;
import com.tlnt.util.AssetBundleReader;
import com.tlnt.util.FileStorage;
import com.tlnt.util.GameUtils;
import com.tlnt.util.HttpClient;
import java.util.concurrent.TimeUnit;

public final class TextureAsset implements Disposable {
   public static final ObjectMap<String, TextureAsset> CACHE = new ObjectMap<>();
   public static final ObjectMap<String, TextureAtlas> ATLAS_CACHE = new ObjectMap<>();
   private static final long SWEEP_EVERY_MS = 10_000L;
   private static final long MIN_IDLE_MS = 35_000L;
   private static final long LARGE_TEX_BYTES = 8L * 1024L * 1024L;
   private static final long LARGE_TEX_MAX_IDLE_MS = 45_000L;
   private static long lastSweepAt;
   private static final Array<TextureAsset> sweepScratch = new Array<>();

   public String path;
   public boolean loaded;
   public TextureRegion region;
   public long lastFetchTime;
   public long lastAccessTime;
   /** True if this asset owns a standalone GPU Texture (safe to dispose on LRU eviction when unpinned). */
   private boolean ownsTexture;
   /** True for UI / HUD / NinePatch / Drawable-held assets that must stay resident while alive. */
   private boolean pinned;
   private long textureBytes;

   private static boolean isMobilePlatform() {
      if (Gdx.app == null) {
         return false;
      }
      Application.ApplicationType t = Gdx.app.getType();
      return t == Application.ApplicationType.Android || t == Application.ApplicationType.iOS;
   }

   private static long idleBudgetBytes() {
      return isMobilePlatform() ? 48L * 1024L * 1024L : 96L * 1024L * 1024L;
   }

   private static long maxIdleMs() {
      return isMobilePlatform() ? 180_000L : 300_000L;
   }

   private static boolean shouldPinByPath(String rawPath) {
      if (rawPath == null || rawPath.isEmpty()) {
         return true;
      }
      String p = rawPath.replace('\\', '/').toLowerCase();
      // World map (3000x2126 = ~25.5 MB VRAM) is explicitly evictable when World Map window is closed!
      if (p.equals("icon/465") || p.equals("icon/465.png") || p.startsWith("maps/") || p.startsWith("map/")
            || p.startsWith("bg/") || p.startsWith("background/") || p.startsWith("tile/")
            || p.startsWith("object/") || p.startsWith("decor/") || p.startsWith("prop/")
            || p.startsWith("portraits/") || p.startsWith("mount/")) {
         return false;
      }
      // Keep HUD/UI/skin/icon textures resident so persistent Drawables/DeformableSprites/NinePatches never break.
      return p.startsWith("ui/") || p.startsWith("skin/") || p.startsWith("font/")
            || p.startsWith("hud/") || p.equals("shadow") || p.equals("shadow.png");
   }

   public final void pin() {
      this.pinned = true;
   }

   public static TextureAsset obtain(String path) {
      sweepIdle(false);
      TextureAsset asset;
      if ((asset = CACHE.get(path)) == null) {
         TextureAsset created = asset = new TextureAsset(path);
         created.loaded = false;
         created.pinned = shouldPinByPath(path);
         CACHE.put(path, asset);
         asset.getRegion();
      }

      return asset;
   }

   /**
    * Reclaims unused standalone map/background/world-map textures (e.g., 25 MB world_map or visited maps)
    * while never disposing pinned UI textures or atlas-backed sprites. Render (GL) thread only.
    */
   public static void sweepIdle(boolean aggressive) {
      long now = System.currentTimeMillis();
      if (!aggressive && now - lastSweepAt < SWEEP_EVERY_MS) {
         return;
      }
      lastSweepAt = now;

      long minIdle = aggressive ? 5_000L : MIN_IDLE_MS;
      long maxIdle = aggressive ? 15_000L : maxIdleMs();
      long budget = aggressive ? 0L : idleBudgetBytes();
      long totalIdleBytes = 0L;

      sweepScratch.clear();
      for (ObjectMap.Entry<String, TextureAsset> e : CACHE.entries()) {
         TextureAsset asset = e.value;
         if (asset == null || !asset.ownsTexture || asset.pinned || asset.region == null) {
            continue;
         }
         long idleFor = now - asset.lastAccessTime;
         if (idleFor >= minIdle) {
            sweepScratch.add(asset);
            totalIdleBytes += asset.textureBytes;
         }
      }
      if (sweepScratch.size == 0) {
         return;
      }

      sweepScratch.sort((a, b) -> Long.compare(a.lastAccessTime, b.lastAccessTime)); // oldest accessed first
      for (int i = 0; i < sweepScratch.size; i++) {
         TextureAsset asset = sweepScratch.get(i);
         long idleFor = now - asset.lastAccessTime;
         boolean hugeIdle = asset.textureBytes >= LARGE_TEX_BYTES && idleFor >= (aggressive ? 5_000L : LARGE_TEX_MAX_IDLE_MS);
         if (!hugeIdle && totalIdleBytes <= budget && idleFor < maxIdle) {
            continue;
         }
         totalIdleBytes -= asset.textureBytes;
         asset.evictTexture();
      }
      sweepScratch.clear();
   }

   /** Called on mobile low-memory warnings (Android onTrimMemory / iOS didReceiveMemoryWarning). Render thread only. */
   public static void trimIdleNow() {
      sweepIdle(true);
   }

   private void evictTexture() {
      if (this.ownsTexture && this.region != null && this.region.getTexture() != null) {
         try {
            this.region.getTexture().dispose();
         } catch (Throwable ignored) {
         }
      }
      this.region = null;
      this.ownsTexture = false;
      this.textureBytes = 0L;
      this.loaded = false;
      this.lastFetchTime = 0L;
   }

   /**
    * Evicts cached external (DataGame) textures and atlases so freshly updated PNGs
    * load straight from disk on the next render frame. Render (GL) thread only.
    */
   public static void clearExternalCache() {
      for (ObjectMap.Entry<String, TextureAsset> e : CACHE.entries()) {
         TextureAsset asset = e.value;
         if (asset == null || asset.path == null) {
            continue;
         }
         if (asset.ownsTexture && asset.region != null && asset.region.getTexture() != null) {
            try {
               asset.region.getTexture().dispose();
            } catch (Throwable ignored) {
            }
         }
         asset.region = null;
         asset.ownsTexture = false;
         asset.textureBytes = 0L;
         asset.lastFetchTime = 0L;
         asset.loaded = false;
      }
      for (ObjectMap.Entry<String, TextureAtlas> e : ATLAS_CACHE.entries()) {
         if (e.value != null) {
            try {
               e.value.dispose();
            } catch (Throwable ignored) {
            }
         }
      }
      ATLAS_CACHE.clear();
      LOGGED_FAILURES.clear();
   }

   public TextureAsset() {
   }

   public TextureAsset(TextureAsset source, int x, int y, int width, int height) {
      if (source != null) {
         source.pin();
         this.region = new TextureRegion(source.getRegion(), x, y, width, height);
      }
      this.pinned = true;
      this.ownsTexture = false;
   }

   public TextureAsset(String path) {
      this.path = path;
      this.pinned = shouldPinByPath(path);
   }

   public final int getWidth() {
      return this.region != null ? this.region.getRegionWidth() : 0;
   }

   public final int getHeight() {
      return this.region != null ? this.region.getRegionHeight() : 0;
   }

   private void setOwnedTexture(Texture texture) {
      if (texture == null) {
         return;
      }
      texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
      this.region = new TextureRegion(texture);
      this.ownsTexture = true;
      this.textureBytes = (long)texture.getWidth() * (long)texture.getHeight() * 4L;
      this.loaded = true;
   }

   public final TextureRegion getRegion() {
      this.lastAccessTime = System.currentTimeMillis();
      if (this.region == null && this.path != null && !this.path.isEmpty()) {
         // Item data from the server uses Windows-style paths (icon\101): Windows accepts '\', Android / iOS do not.
         String normalized = this.path.replace('\\', '/');
         if (LglvAssetPaths.isTransparentPlaceholder(normalized)) {
            this.region = LglvAssetPaths.getTransparent1x1();
            this.ownsTexture = false;
            this.loaded = true;
            return this.region;
         }
         String noExt = normalized.endsWith(".png") ? normalized.substring(0, normalized.length() - 4) : normalized;
         String fileName;
         String pngName = fileName = LglvAssetPaths.resolvePreferredPng(noExt);
         // Check loose external DataGame PNG first so OTA patches can override ANY bundled UI/icon/skin image!
         FileHandle externalLoose = !this.path.startsWith("http") ? FileStorage.getExternalFile(fileName) : null;
         if (externalLoose == null || !externalLoose.exists()) {
            if (pngName.contains("/")) {
               String atlasName = fileName.substring(0, fileName.lastIndexOf("/"));
               int nameStart = fileName.lastIndexOf("/") + 1;
               String regionName = fileName.substring(nameStart, fileName.lastIndexOf(".png"));
               TextureAtlas atlas;
               if ((atlas = ATLAS_CACHE.get(atlasName)) == null) {
                  FileHandle atlasFile;
                  if ((atlasFile = FileStorage.getExternalFile(atlasName + ".atlas")).exists()) {
                     atlas = new com.tlnt.core.asset.EncryptedTextureAtlas(atlasFile);
                     ATLAS_CACHE.put(atlasName, atlas);
                  } else if ((atlasFile = Gdx.files.internal("images/" + atlasName + ".atlas")).exists()) {
                     atlas = new TextureAtlas(atlasFile);
                     ATLAS_CACHE.put(atlasName, atlas);
                  }
               }

               if (atlas != null) {
                  this.region = atlas.findRegion(regionName);
                  if (this.region != null) {
                     this.ownsTexture = false;
                     return this.region;
                  }
               }
            }
         }

         if (this.path.startsWith("http")) {
            if (GameUtils.hasElapsed(this.lastFetchTime, 5000)) {
               this.lastFetchTime = System.currentTimeMillis();
               TaskScheduler.schedule(() -> {
                  byte[] bytes = HttpClient.downloadBytes(this.path, 1, null, null);
                  Gdx.app.postRunnable(() -> this.applyTextureBytes(bytes));
               }, 0L, TimeUnit.MILLISECONDS);
            }
         } else {
            FileHandle file;
            if ((file = FileStorage.getExternalFile(fileName)).exists()) {
               if (GameState.textureDecryptKey != null || GameUtils.hasElapsed(this.lastFetchTime, 1000)) {
                  this.lastFetchTime = System.currentTimeMillis();
                  byte[] fileBytes = file.readBytes();
                  Pixmap pm = null;
                  try {
                     pm = GameUtils.decodeEncryptedPixmap(fileBytes, GameState.textureDecryptKey);
                     if (pm != null) {
                        this.setOwnedTexture(new Texture(pm));
                     } else if (GameState.textureDecryptKey != null) {
                        logFailure(fileName, "giai ma loi (key " + GameState.textureDecryptKey.length + " byte, file " + fileBytes.length + " byte)");
                     }
                  } catch (Throwable e2) {
                     logFailure(fileName, "giai ma loi (file " + fileBytes.length + " byte): " + e2);
                  } finally {
                     if (pm != null) {
                        pm.dispose();
                     }
                  }
               }
            } else if ((file = Gdx.files.internal("images/" + fileName)).exists()) {
               this.setOwnedTexture(new Texture(file));
            } else {
               FileHandle indexFile;
               if (!(indexFile = Gdx.files.internal("packs/images.index")).exists()) {
                  indexFile = FileStorage.getExternalFile("packs/images.index");
               }

               byte[] entryBytes;
               if (indexFile.exists() && (entryBytes = AssetBundleReader.readBundleEntry(indexFile, fileName)) != null) {
                  this.setOwnedTexture(createTexture(entryBytes));
               } else {
                  logFailure(fileName, "khong thay (" + FileStorage.getExternalFile(fileName).path() + ")");
               }
            }
         }
      }

      return this.region;
   }

   private static final ObjectMap<String, Boolean> LOGGED_FAILURES = new ObjectMap<>();

   // getRegion retries every frame while the image is missing -> log each path only once
   private static void logFailure(String fileName, String reason) {
      if (LOGGED_FAILURES.containsKey(fileName)) return;
      LOGGED_FAILURES.put(fileName, Boolean.TRUE);
      Gdx.app.error("TextureAsset", fileName + ": " + reason);
   }

   public final void applyTextureBytes(byte[] bytes) {
      if (bytes != null && bytes.length > 0) {
         Texture old = (this.ownsTexture && this.region != null) ? this.region.getTexture() : null;
         Texture fresh = createTexture(bytes);
         if (fresh != null) {
            this.setOwnedTexture(fresh);
            if (old != null && old != fresh) {
               try {
                  old.dispose();
               } catch (Throwable ignored) {
               }
            }
         }
      }
   }

   public static Texture createTexture(byte[] bytes) {
      Pixmap pixmap = GameUtils.decodePixmapFast(bytes);
      if (pixmap == null) {
         pixmap = new Pixmap(bytes, 0, bytes.length);
      }
      try {
         return new Texture(pixmap);
      } finally {
         pixmap.dispose();
      }
   }

   @Override
   public final void dispose() {
      this.evictTexture();
   }

}
