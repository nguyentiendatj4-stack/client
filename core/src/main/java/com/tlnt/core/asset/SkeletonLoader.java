package com.tlnt.core.asset;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import com.tlnt.core.GameState;
import com.tlnt.core.TaskScheduler;
import com.tlnt.engine.util.NamedPair;
import com.tlnt.thirdparty.spine.AnimationState;
import com.tlnt.thirdparty.spine.Skeleton;
import com.tlnt.thirdparty.spine.SkeletonBinary;
import com.tlnt.thirdparty.spine.SkeletonData;
import com.tlnt.thirdparty.spine.SkeletonJson;
import com.tlnt.util.FileStorage;
import java.util.IdentityHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Loads + keeps Spine skeletons by (name, scale). Render (GL) thread only.
 *
 * <p>Memory release (2026-10-19): the original kept EVERY loaded atlas until the game closed — textures are decompressed
 * RGBA at 4 bytes/pixel, each 2048² page = 16 MB; skill effects for 5 weapons ~230 MB, each character outfit ~17 MB, mobs ~5-15 MB.
 * Now each entry counts the (AnimationState, Skeleton) pairs in use; when the total texture size of UNUSED entries exceeds
 * {@link #IDLE_BUDGET_BYTES} the least recently used entry is disposed first (LRU), and entries idle longer than {@link #MAX_IDLE_MS}
 * are dropped too. The first version (drop after 90 s) made walking back and forth between a few maps reload + re-upload textures
 * constantly -> CPU spiked ~20% on every map change; the RAM budget keeps familiar maps while still capping RAM. Callers that
 * only obtain and never release (dialogs, labels...) merely keep that entry alive — safe.
 */
public final class SkeletonLoader {
   public static final ObjectMap<String, SkeletonCacheEntry> skeletonCache = new ObjectMap<>();
   public static final ObjectSet<String> loadingKeys = new ObjectSet<>();
   /** Total texture bytes kept for idle entries on Desktop (128 MB) vs Mobile (64 MB) to keep RAM low without map-switch reloads. */
   static final long IDLE_BUDGET_DESKTOP_BYTES = 128L * 1024 * 1024;
   static final long IDLE_BUDGET_MOBILE_BYTES = 64L * 1024 * 1024;
   /** Entries released more recently than this are kept (map change -> coming straight back). */
   static final long MIN_IDLE_MS = 30_000L;
   /** Entries idle longer than this are dropped even when under the budget (3 min mobile / 8 min desktop). */
   static final long MAX_IDLE_DESKTOP_MS = 8 * 60_000L;
   static final long MAX_IDLE_MOBILE_MS = 3 * 60_000L;
   private static final long SWEEP_EVERY_MS = 10_000L;
   /** Pair in use -> its cache entry (double release / releasing an unknown pair = ignored, no miscount). */
   private static final IdentityHashMap<NamedPair<?, ?>, SkeletonCacheEntry> LIVE = new IdentityHashMap<>();
   private static long lastSweepAt;

   private static boolean isMobilePlatform() {
      if (Gdx.app == null) {
         return false;
      }
      Application.ApplicationType t = Gdx.app.getType();
      return t == Application.ApplicationType.Android || t == Application.ApplicationType.iOS;
   }

   private static long idleBudgetBytes() {
      return isMobilePlatform() ? IDLE_BUDGET_MOBILE_BYTES : IDLE_BUDGET_DESKTOP_BYTES;
   }

   private static long maxIdleMs() {
      return isMobilePlatform() ? MAX_IDLE_MOBILE_MS : MAX_IDLE_DESKTOP_MS;
   }

   public static void init() {
   }

   /**
    * Flushes cached Spine skeletons so freshly downloaded DataGame updates (.json / .atlas / .png)
    * reload immediately on next obtain. Render (GL) thread only.
    */
   public static void clearAllForReload() {
      for (ObjectMap.Entry<String, SkeletonCacheEntry> e : skeletonCache.entries()) {
         SkeletonCacheEntry entry = e.value;
         if (entry != null && entry.inUse <= 0) {
            try {
               entry.dispose();
            } catch (Throwable ignored) {
            }
         }
      }
      skeletonCache.clear();
      loadingKeys.clear();
      LIVE.clear();
   }

   public static NamedPair<AnimationState, Skeleton> obtainSkeleton(String name, float scale, SkeletonLoader.AnimationMixConfig mixConfig) {
      sweep();
      String cacheKey = name + scale;
      if (!skeletonCache.containsKey(cacheKey) && !loadingKeys.contains(cacheKey)) {
         loadingKeys.add(cacheKey);
         FileHandle extAtlas = findExternalAtlas(name);
         FileHandle intAtlas = findInternalAtlas(name);
         if (extAtlas != null) {
            FileHandle skeletonFile = findExternalSkeletonFile(name);
            if (skeletonFile != null) {
               if (intAtlas != null) {
                  // External OTA patch overriding a built-in UI skeleton (e.g. ui/logo): load synchronously so UI constructors never get null.
                  TextureAtlas atlas = null;
                  try {
                     atlas = new EncryptedTextureAtlas(extAtlas);
                     SkeletonData skeletonData = readSkeletonFile(skeletonFile, atlas, scale / 100.0F);
                     if (skeletonData != null) {
                        skeletonCache.put(cacheKey, new SkeletonCacheEntry(skeletonData, mixConfig, atlas));
                        atlas = null;
                     }
                  } catch (Throwable ignored) {
                  } finally {
                     if (atlas != null) {
                        atlas.dispose();
                     }
                  }
                  if (!skeletonCache.containsKey(cacheKey)) {
                     // Fallback to internal if external override was malformed
                     TextureAtlas fallbackAtlas = new TextureAtlas(intAtlas);
                     SkeletonData fallbackData = readSkeletonFile(findInternalSkeletonFile(name), fallbackAtlas, scale / 100.0F);
                     if (fallbackData != null) {
                        skeletonCache.put(cacheKey, new SkeletonCacheEntry(fallbackData, mixConfig, fallbackAtlas));
                     } else {
                        fallbackAtlas.dispose();
                     }
                  }
                  loadingKeys.remove(cacheKey);
               } else {
                  // Offload disk I/O + AES decryption + CPU PNG decoding completely off the GL render thread!
                  TaskScheduler.schedule(
                        new SkeletonLoadTask(extAtlas, skeletonFile, scale / 100.0F, name, cacheKey, mixConfig, GameState.atlasDecryptKey),
                        0L,
                        TimeUnit.MILLISECONDS);
               }
            } else {
               loadingKeys.remove(cacheKey);
            }
         } else if (intAtlas != null) {
            TextureAtlas atlas = new TextureAtlas(intAtlas);
            SkeletonData skeletonData = readSkeletonFile(findInternalSkeletonFile(name), atlas, scale / 100.0F);
            if (skeletonData != null) {
               skeletonCache.put(cacheKey, new SkeletonCacheEntry(skeletonData, mixConfig, atlas));
            } else {
               atlas.dispose();
            }

            loadingKeys.remove(cacheKey);
         } else {
            loadingKeys.remove(cacheKey);
         }
      }

      SkeletonCacheEntry entry;
      if ((entry = skeletonCache.get(cacheKey)) == null) {
         return null;
      } else {
         NamedPair<AnimationState, Skeleton> pair;
         (pair = new NamedPair<>(name)).first = entry.obtainAnimationState();
         pair.second = entry.obtainSkeleton();
         entry.inUse++;
         LIVE.put(pair, entry);
         return pair;
      }
   }

   /**
    * Returns a pair obtained earlier. Skeleton / AnimationState are not returned to the pool (the original looked up the cache
    * by name without the scale, so they were never actually reused — kept that way so old skins / colors do not leak to another
    * entity); only the user count is decremented.
    */
   public static void releaseSkeleton(NamedPair<AnimationState, Skeleton> pair) {
      if (pair != null) {
         SkeletonCacheEntry entry = LIVE.remove(pair);
         if (entry != null) {
            if (pair.first != null) {
               pair.first.clearListeners();
            }
            if (--entry.inUse <= 0) {
               entry.inUse = 0;
               entry.idleSince = System.currentTimeMillis();
            }
         }
      }
   }

   /**
    * Every {@link #SWEEP_EVERY_MS}: among unused entries (≥ {@link #MIN_IDLE_MS}) — drop those idle longer than {@link #maxIdleMs()}, then
    * if the remaining texture total exceeds {@link #idleBudgetBytes()}, drop the least recently used ones until under the budget.
    */
   private static void sweep() {
      sweepInternal(false);
   }

   /** Immediately disposes all currently unused (inUse == 0) skeleton atlases on low-memory warnings. Render thread only. */
   public static void trimIdleNow() {
      sweepInternal(true);
   }

   private static void sweepInternal(boolean aggressive) {
      long now = System.currentTimeMillis();
      if (!aggressive && now - lastSweepAt < SWEEP_EVERY_MS) {
         return;
      }
      lastSweepAt = now;
      long minIdle = aggressive ? 0L : MIN_IDLE_MS;
      long maxIdle = aggressive ? 0L : maxIdleMs();
      long budget = aggressive ? 0L : idleBudgetBytes();
      Array<String> idle = null;
      long idleBytes = 0;
      for (ObjectMap.Entry<String, SkeletonCacheEntry> e : skeletonCache.entries()) {
         SkeletonCacheEntry entry = e.value;
         if (entry.inUse == 0 && entry.atlas != null && now - entry.idleSince >= minIdle) {
            if (idle == null) {
               idle = new Array<>();
            }
            idle.add(e.key);
            idleBytes += entry.textureBytes();
         }
      }
      if (idle == null) {
         return;
      }
      idle.sort((a, b) -> Long.compare(skeletonCache.get(a).idleSince, skeletonCache.get(b).idleSince)); // oldest first
      for (String key : idle) {
         SkeletonCacheEntry entry = skeletonCache.get(key);
         if (entry == null) {
            continue;
         }
         if (!aggressive && idleBytes <= budget && now - entry.idleSince < maxIdle) {
            break; // from here on newer: keep
         }
         idleBytes -= entry.textureBytes();
         skeletonCache.remove(key);
         entry.dispose();
      }
   }

   /** Finds an internal atlas under {@code skeletons/}, supporting both {@code .atlas} and FlowBoneEditor's {@code .atlas.txt}. */
   static FileHandle findInternalAtlas(String name) {
      FileHandle atlas = Gdx.files.internal("skeletons/" + name + ".atlas");
      if (atlas.exists()) {
         return atlas;
      }
      FileHandle atlasTxt = Gdx.files.internal("skeletons/" + name + ".atlas.txt");
      return atlasTxt.exists() ? atlasTxt : null;
   }

   /** Finds an internal skeleton file, preferring Spine 3.8 {@code .json} (FlowBoneEditor) and falling back to {@code .skel} / {@code .skel.bytes}. */
   static FileHandle findInternalSkeletonFile(String name) {
      FileHandle json = Gdx.files.internal("skeletons/" + name + ".json");
      if (json.exists()) {
         return json;
      }
      FileHandle skel = Gdx.files.internal("skeletons/" + name + ".skel");
      if (skel.exists()) {
         return skel;
      }
      FileHandle skelBytes = Gdx.files.internal("skeletons/" + name + ".skel.bytes");
      return skelBytes.exists() ? skelBytes : null;
   }

   /** Finds an external atlas in extracted DataGame storage ({@code .atlas} or FlowBoneEditor {@code .atlas.txt}). */
   static FileHandle findExternalAtlas(String name) {
      FileHandle atlas = FileStorage.getExternalFile(name + ".atlas");
      if (atlas.exists()) {
         return atlas;
      }
      FileHandle atlasTxt = FileStorage.getExternalFile(name + ".atlas.txt");
      return atlasTxt.exists() ? atlasTxt : null;
   }

   /** Finds an external skeleton file in extracted DataGame storage ({@code .json}, {@code .skel}, or {@code .skel.bytes}). */
   static FileHandle findExternalSkeletonFile(String name) {
      FileHandle json = FileStorage.getExternalFile(name + ".json");
      if (json.exists()) {
         return json;
      }
      FileHandle skel = FileStorage.getExternalFile(name + ".skel");
      if (skel.exists()) {
         return skel;
      }
      FileHandle skelBytes = FileStorage.getExternalFile(name + ".skel.bytes");
      return skelBytes.exists() ? skelBytes : null;
   }

   /** Parses either Spine 3.8 JSON ({@code .json}) or Spine 4.2 binary ({@code .skel} / {@code .skel.bytes}). */
   static SkeletonData readSkeletonFile(FileHandle skeletonFile, TextureAtlas atlas, float loaderScale) {
      if (skeletonFile == null || !skeletonFile.exists()) {
         return null;
      }
      try {
         if (skeletonFile.name().toLowerCase().endsWith(".json")) {
            SkeletonJson jsonLoader = new SkeletonJson(atlas);
            jsonLoader.setScale(loaderScale);
            return jsonLoader.readSkeletonData(skeletonFile);
         }
         SkeletonBinary binary = new SkeletonBinary(atlas);
         binary.setScale(loaderScale);
         return binary.readSkeletonData(skeletonFile);
      } catch (Exception e) {
         if (Gdx.app != null) {
            Gdx.app.error("SkeletonLoader", "Failed to load skeleton: " + skeletonFile.path(), e);
         }
         return null;
      }
   }

   static void failedAllowRetry(String cacheKey, boolean allowRetry) {
      if (Gdx.app == null) {
         return;
      }
      Gdx.app.postRunnable(() -> {
         if (allowRetry) {
            loadingKeys.remove(cacheKey);
         }
      });
   }

   /** A background thread finished loading an external skeleton file (.json or .skel): put it in the cache on the render thread (ObjectMap is not thread-safe). */
   static void loaded(String cacheKey, SkeletonData data, AnimationMixConfig mixConfig, TextureAtlas atlas) {
      Gdx.app.postRunnable(() -> {
         if (data != null) {
            skeletonCache.put(cacheKey, new SkeletonCacheEntry(data, mixConfig, atlas));
            loadingKeys.remove(cacheKey);
         } else if (atlas != null) {
            atlas.dispose(); // broken file: keep the "loading" key like the original -> no endless reload attempts
         }
      });
   }

   public static class AnimationMixConfig {
      public float defaultMix;
      public Array<SkeletonLoader.AnimationMixEntry> mixEntries = new Array<>();

      public AnimationMixConfig() {
         this(0.0F);
      }

      public AnimationMixConfig(float defaultMix) {
         this.defaultMix = defaultMix;
      }
   }

   public static class AnimationMixEntry {
   }
}
