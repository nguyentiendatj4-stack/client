package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.tlnt.engine.input.InputHandler;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.ui.window.GamePanel;

public final class JoystickPanel extends GamePanel {
   public MovementJoystick joystick;

   public JoystickPanel(RenderContext renderContext) {
      super(renderContext);
      this.setSize(248.0F, 248.0F);
      this.applyLayout();
      this.add(this.joystick = new MovementJoystick(this, 44.0F, super.renderContext)).grow();
      this.joystick.setKnobRadius(56.0F);
   }

   public final void applyLayout() {
      boolean isIOS = Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.iOS;
      this.setPosition(
         (isIOS ? 76.0F : 42.0F) + com.tlnt.core.HudLayoutConfig.joyOffsetX(isIOS),
         92.0F + com.tlnt.core.HudLayoutConfig.joyOffsetY(isIOS)
      );
   }

   @Override
   public final void onUpdate(float delta) {
      InputHandler.getInstance().setMoveDirection(this.joystick.getKnobPercentX(), this.joystick.getKnobPercentY());
   }
}
