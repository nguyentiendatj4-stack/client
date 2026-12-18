package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.ui.widget.ShapeButton;

public final class ChatButton extends ShapeButton {

   public ChatButton(RenderContext renderContext) {
      super(renderContext);
      this.setSize(80.0F, 80.0F);
      this.applyLayout();
      this.addListener(new DuelRequestClickListener(this));
   }

   public final void applyLayout() {
      boolean isIOS = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.iOS;
      float posX = (float)(WorldConfig.VIEWPORT_WIDTH - (isIOS ? 180 : 70)) + com.tlnt.core.HudLayoutConfig.rightOffsetX(isIOS);
      this.setPosition(posX, 560.0F + com.tlnt.core.HudLayoutConfig.rightOffsetY(isIOS), 20);
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (this.isPressed()) {
         super.renderContext.setBatchColor(Color.LIGHT_GRAY);
      }

      super.renderContext
         .drawTextureSized(TextureAsset.obtain("ui/36"), this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
      super.renderContext.resetBatchColor();
   }

}
