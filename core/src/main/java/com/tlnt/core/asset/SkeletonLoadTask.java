package com.tlnt.core.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.tlnt.core.TaskScheduler;
import com.tlnt.thirdparty.spine.SkeletonBinary;
import com.tlnt.thirdparty.spine.SkeletonData;
import com.tlnt.util.FileStorage;
import java.util.concurrent.TimeUnit;

public final class SkeletonLoadTask implements Runnable {
   public SkeletonLoader.AnimationMixConfig mixConfig;
   public String cacheKey;
   public String skeletonName;
   public SkeletonBinary skeletonBinary;
   public TextureAtlas atlas;
   public FileHandle atlasFile;
   public FileHandle skeletonFile;
   public float loaderScale;
   public byte[] aesKey;

   /** Full async path: decodes atlas PNGs off the GL thread, uploads Textures briefly on GL thread, then parses skeleton off-thread. */
   public SkeletonLoadTask(
         FileHandle atlasFile,
         FileHandle skeletonFile,
         float loaderScale,
         String skeletonName,
         String cacheKey,
         SkeletonLoader.AnimationMixConfig mixConfig,
         byte[] aesKey) {
      this.atlasFile = atlasFile;
      this.skeletonFile = skeletonFile;
      this.loaderScale = loaderScale;
      this.skeletonName = skeletonName;
      this.cacheKey = cacheKey;
      this.mixConfig = mixConfig;
      this.aesKey = aesKey;
   }

   public SkeletonLoadTask(
         FileHandle skeletonFile,
         float loaderScale,
         String skeletonName,
         String cacheKey,
         SkeletonLoader.AnimationMixConfig mixConfig,
         TextureAtlas atlas) {
      this.skeletonFile = skeletonFile;
      this.loaderScale = loaderScale;
      this.skeletonName = skeletonName;
      this.cacheKey = cacheKey;
      this.mixConfig = mixConfig;
      this.atlas = atlas;
   }

   public SkeletonLoadTask(
         SkeletonBinary skeletonBinary,
         String skeletonName,
         String cacheKey,
         SkeletonLoader.AnimationMixConfig mixConfig,
         TextureAtlas atlas) {
      this(skeletonBinary, skeletonName, cacheKey, mixConfig);
      this.atlas = atlas;
   }

   public SkeletonLoadTask(
         SkeletonBinary skeletonBinary,
         String skeletonName,
         String cacheKey,
         SkeletonLoader.AnimationMixConfig mixConfig) {
      this.skeletonBinary = skeletonBinary;
      this.skeletonName = skeletonName;
      this.cacheKey = cacheKey;
      this.mixConfig = mixConfig;
   }

   @Override
   public final void run() {
      // Async atlas path: disk I/O + AES decryption + CPU PNG decoding happen entirely off the GL thread.
      if (this.atlas == null && this.atlasFile != null) {
         EncryptedTextureAtlas.PreparedAtlas prepared = null;
         try {
            prepared = EncryptedTextureAtlas.prepareDataAsync(this.atlasFile, this.aesKey);
         } catch (Throwable e) {
            if (Gdx.app != null) {
               Gdx.app.error("SkeletonLoadTask", "Failed to decode atlas: " + this.atlasFile.path(), e);
            }
            SkeletonLoader.failedAllowRetry(this.cacheKey, false);
            return;
         }
         if (prepared.missingKey) {
            prepared.disposePixmaps();
            // Decryption key (opcode 59) not received yet — release loadingKey so it retries cleanly once logged in.
            SkeletonLoader.failedAllowRetry(this.cacheKey, true);
            return;
         }
         final EncryptedTextureAtlas.PreparedAtlas ready = prepared;
         if (Gdx.app == null) {
            ready.disposePixmaps();
            return;
         }
         Gdx.app.postRunnable(() -> {
            EncryptedTextureAtlas uploadedAtlas;
            try {
               uploadedAtlas = EncryptedTextureAtlas.fromPrepared(ready);
            } catch (Throwable e) {
               ready.disposePixmaps();
               Gdx.app.error("SkeletonLoadTask", "GL upload failed for atlas: " + this.atlasFile.path(), e);
               SkeletonLoader.failedAllowRetry(this.cacheKey, false);
               return;
            }
            TaskScheduler.schedule(
                  new SkeletonLoadTask(this.skeletonFile, this.loaderScale, this.skeletonName, this.cacheKey, this.mixConfig, uploadedAtlas),
                  0L,
                  TimeUnit.MILLISECONDS);
         });
         return;
      }

      SkeletonData skeletonData;
      if (this.skeletonFile != null) {
         skeletonData = SkeletonLoader.readSkeletonFile(this.skeletonFile, this.atlas, this.loaderScale);
      } else {
         skeletonData = this.skeletonBinary.readSkeletonData(FileStorage.getExternalFile(this.skeletonName + ".skel"));
      }
      SkeletonLoader.loaded(this.cacheKey, skeletonData, this.mixConfig, this.atlas);
   }
}
