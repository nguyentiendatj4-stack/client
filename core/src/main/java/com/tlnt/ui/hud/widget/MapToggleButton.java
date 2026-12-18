package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameMain;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.WindowType;

public final class MapToggleButton extends ShapeButton {
   public TextureAsset normalTexture;

   public MapToggleButton(RenderContext renderContext) {
      super(renderContext);
      this.normalTexture = TextureAsset.obtain("ui/209");
      this.setSize(63.0F, 63.0F);
      if (Gdx.app.getType() != Application.ApplicationType.iOS) {
         this.setPosition(
            (float)(WorldConfig.VIEWPORT_WIDTH - 583),
            (float)(WorldConfig.VIEWPORT_HEIGHT - 15),
            18
         );
      } else {
         this.setPosition(
            (float)(WorldConfig.VIEWPORT_WIDTH - 638),
            (float)(WorldConfig.VIEWPORT_HEIGHT - 30),
            18
         );
      }
      this.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.MINI_MAP_POPUP);
         }
      });
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (this.isPressed()) {
         super.renderContext.setBatchColor(Color.LIGHT_GRAY);
      }
      super.renderContext.drawTextureSized(this.normalTexture, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
      super.renderContext.resetBatchColor();
   }

}
