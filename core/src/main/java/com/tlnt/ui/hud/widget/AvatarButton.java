package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.ui.widget.ShapeButton;

public final class AvatarButton extends ShapeButton {

   public AvatarButton(RenderContext renderContext) {
      super(renderContext);
      this.setSize(214.0F, 214.0F);
      this.applyLayout();
      this.addListener(new AvatarButtonClickListener(this));
   }

   public final void applyLayout() {
      boolean isIOS = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.iOS;
      float posX = (float)(WorldConfig.VIEWPORT_WIDTH - (isIOS ? 192 : 82)) + com.tlnt.core.HudLayoutConfig.rightOffsetX(isIOS);
      this.setPosition(posX, 180.0F + com.tlnt.core.HudLayoutConfig.rightOffsetY(isIOS), 20);
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (this.isPressed()) {
         super.renderContext
            .drawTextureSized(
               TextureAsset.obtain("ui/173"),
               this.getX() + this.getWidth() * 0.03F,
               this.getY() + this.getHeight() * 0.03F,
               this.getWidth() * 0.94F,
               this.getHeight() * 0.94F,
               Anchor.BOTTOM_LEFT
            );
      } else {
         super.renderContext
            .drawTextureSized(
               TextureAsset.obtain("ui/174"), this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT
            );
      }
   }

}
