package com.tlnt.thirdparty.spine;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.tlnt.thirdparty.spine.attachment.AtlasAttachmentLoader;
import com.tlnt.thirdparty.spine.attachment.AttachmentLoader;

public abstract class SkeletonLoader {
   public final AttachmentLoader attachmentLoader;
   public float scale = 1.0F;

   public SkeletonLoader(TextureAtlas atlas) {
      this(new AtlasAttachmentLoader(atlas));
   }

   public SkeletonLoader(AttachmentLoader attachmentLoader) {
      if (attachmentLoader == null) {
         throw new IllegalArgumentException("attachmentLoader cannot be null.");
      }
      this.attachmentLoader = attachmentLoader;
   }

   public final void setScale(float scale) {
      if (scale == 0.0F) {
         throw new IllegalArgumentException("scale cannot be 0.");
      } else {
         this.scale = scale;
      }
   }

}
