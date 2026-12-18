package com.tlnt.core.asset;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.tlnt.thirdparty.spine.SkeletonBinary;
import com.tlnt.thirdparty.spine.SkeletonData;
import com.tlnt.util.FileStorage;

public final class SkeletonLoadTask implements Runnable {
   public SkeletonLoader.AnimationMixConfig mixConfig;
   public String cacheKey;
   public String skeletonName;
   public SkeletonBinary skeletonBinary;
   public TextureAtlas atlas;
   public FileHandle skeletonFile;
   public float loaderScale;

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
      SkeletonData skeletonData;
      if (this.skeletonFile != null) {
         skeletonData = SkeletonLoader.readSkeletonFile(this.skeletonFile, this.atlas, this.loaderScale);
      } else {
         skeletonData = this.skeletonBinary.readSkeletonData(FileStorage.getExternalFile(this.skeletonName + ".skel"));
      }
      SkeletonLoader.loaded(this.cacheKey, skeletonData, this.mixConfig, this.atlas);
   }
}
