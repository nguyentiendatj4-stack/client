package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameDataLoader;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.CompositeSprite;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.ui.widget.ShapeButton;

/**
 * In-HUD quick button to fetch and apply the latest DataGame update directly inside the client.
 */
public final class UpdateNowHudButton extends ShapeButton {
   public CompositeSprite buttonSprite;

   public UpdateNowHudButton(RenderContext renderContext) {
      super(renderContext);
      this.buttonSprite = CompositeSprite.obtain("ui/10", "ui/11", "ui/12", false);
      this.setSize(128.0F, 40.0F);
      float posY = (float)(WorldConfig.VIEWPORT_HEIGHT - 186);
      this.setPosition(148.0F, posY, 10);
      this.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            GameDataLoader.triggerManualUpdate();
         }
      });
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (this.isPressed()) {
         super.renderContext.setBatchColor(Color.LIGHT_GRAY);
      }

      super.renderContext.drawCompositeSprite(this.buttonSprite, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
      RenderContext ctx = super.renderContext;
      BitmapFont font = FontManager.DEFAULT_FONT;
      String label = "Cập nhật";
      float textX = this.getX() + this.getWidth() / 2.0F;
      float textY = this.getY() + this.getHeight() / 1.85F;
      ctx.drawTextColorName(font, label, textX, textY, Anchor.CENTER, 18.0F, "#FFF2C6");
      super.renderContext.resetBatchColor();
   }
}
