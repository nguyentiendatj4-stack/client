package com.tlnt.engine.render;

import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Null;
import com.badlogic.gdx.utils.ObjectMap;

public final class CompositeSprite {
   public static final ObjectMap<Integer, CompositeSprite> CACHE = new ObjectMap<>();
   public final TextureAsset startTexture;
   public final TextureAsset middleTexture;
   public final TextureAsset endTexture;
   public final TextureAsset ninePatchTexture;
   public final int ninePatchPadX;
   public final int ninePatchPadY;
   public final boolean vertical;
   public String startPath;
   public String middlePath;
   public String endPath;
   private NinePatch cachedNinePatch;
   private TextureRegion cachedNinePatchRegion;
   private float cachedScaleX = 1.0F;
   private float cachedScaleY = 1.0F;

   /** Drops cached NinePatch wrappers so freshly patched DataGame UI sprites rebuild cleanly on next draw. */
   public static void clearCacheForReload() {
      for (ObjectMap.Entry<Integer, CompositeSprite> e : CACHE.entries()) {
         if (e.value != null) {
            e.value.cachedNinePatch = null;
            e.value.cachedNinePatchRegion = null;
         }
      }
   }

   /** Returns a cached NinePatch matching current target size (zero per-frame allocation). */
   public NinePatch getOrCreateNinePatch(TextureRegion r, float width, float height) {
      int rw = r.getRegionWidth();
      int rh = r.getRegionHeight();
      int px = Math.min(this.ninePatchPadX, Math.max(1, rw / 3));
      int py = Math.min(this.ninePatchPadY, Math.max(1, rh / 3));
      float sx = (px * 2.0F > width && width > 0.0F) ? width / (px * 2.0F) : 1.0F;
      float sy = (py * 2.0F > height && height > 0.0F) ? height / (py * 2.0F) : 1.0F;
      if (this.cachedNinePatch == null || this.cachedNinePatchRegion != r
            || Math.abs(this.cachedScaleX - sx) > 0.005F || Math.abs(this.cachedScaleY - sy) > 0.005F) {
         NinePatch np = new NinePatch(r, px, px, py, py);
         if (sx < 1.0F || sy < 1.0F) {
            np.scale(sx, sy);
         }
         this.cachedNinePatch = np;
         this.cachedNinePatchRegion = r;
         this.cachedScaleX = sx;
         this.cachedScaleY = sy;
      }
      return this.cachedNinePatch;
   }

   public static CompositeSprite obtain(String startPath, String middlePath, String endPath, boolean vertical) {
      int hash = hashString(startPath, -2128831035);
      hash = hashString(middlePath, hash);
      int hashValue = hashString(endPath, hash);
      int verticalBit;
      if (false) {
         verticalBit = 1;
      } else {
         verticalBit = 0;
      }

      hashValue ^= verticalBit;
      if ((hash = hashValue * 16777619) == 0) {
         hash = 1;
      }

      int attempt = 0;

      while (true) {
         int key = hash + attempt;
         CompositeSprite cached;
         if ((cached = CACHE.get(key)) == null) {
            CompositeSprite created = new CompositeSprite(startPath, middlePath, endPath, false);
            CACHE.put(key, created);
            return created;
         }

         if (!cached.vertical && stringEquals(cached.startPath, startPath) && stringEquals(cached.middlePath, middlePath) && stringEquals(cached.endPath, endPath)) {
            return cached;
         }

         attempt++;
      }
   }

   public CompositeSprite(String startPath, String middlePath, String endPath, boolean vertical) {
      this.startPath = startPath;
      this.middlePath = middlePath;
      this.endPath = endPath;
      this.startTexture = TextureAsset.obtain(startPath);
      this.middleTexture = TextureAsset.obtain(middlePath);
      this.endTexture = TextureAsset.obtain(endPath);
      LglvUiTheme.NinePatchSpec npSpec = LglvUiTheme.lookup(startPath, middlePath, endPath);
      if (npSpec != null) {
         this.ninePatchTexture = TextureAsset.obtain(npSpec.path);
         this.ninePatchTexture.pin();
         this.ninePatchPadX = npSpec.padX;
         this.ninePatchPadY = npSpec.padY;
      } else {
         this.ninePatchTexture = null;
         this.ninePatchPadX = 0;
         this.ninePatchPadY = 0;
      }
      this.vertical = vertical;
   }

   public static boolean stringEquals(@Null String a, @Null String b) {
      if (a == b) {
         return true;
      } else {
         return ((a != null && b != null ? (a.equals(b) ? 1 : 0) : 0) != 0);
      }
   }

   public static int hashString(@Null String str, int hash) {
      if (str == null) {
         int mixed;
         int hashValue = mixed = hash ^ 255;
         return hashValue * 16777619;
      } else {
         int i = 0;

         for (int length = str.length(); i < length; i++) {
            hash = (hash ^ str.charAt(i)) * 16777619;
         }

         return hash;
      }
   }
}
