package com.tlnt.engine.physics.collider;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.tlnt.engine.physics.BodyComponent;
import com.tlnt.engine.physics.Entity;

public class BoxCollider extends Collider {
   public final PolygonShape autoFlipEnabled;
   public float projectile2;
   public float lastTemplate;
   public Vector2 offset;

   public BoxCollider(float halfWidth, float halfHeight, Vector2 offset, Entity entity) {
      this(halfWidth, halfHeight, offset, new FixtureDef(), entity);
   }

   public BoxCollider(float halfWidth, float halfHeight, Vector2 offset, FixtureDef fixtureDef, Entity entity) {
      super(fixtureDef, entity);
      halfWidth /= 100.0F;
      halfHeight /= 100.0F;
      this.projectile2 = halfWidth * 2.0F;
      this.lastTemplate = halfHeight * 2.0F;
      this.offset = offset.cpy().scl(0.01F);
      // Clamp tiny thin colliders (>= 0.03m) and use setAsBox(hx, hy, center, 0) directly so
      // JBox2D (WebGL) never hits its linearSlop vertex-welding AssertionError on 1px walls/triggers.
      float safeHalfW = Math.max(0.03F, halfWidth);
      float safeHalfH = Math.max(0.03F, halfHeight);
      this.autoFlipEnabled = new PolygonShape();
      this.autoFlipEnabled.setAsBox(safeHalfW, safeHalfH, this.offset, 0.0F);
   }

   @Override
   public final void onAdded() {
      super.onAdded();
      this.getEntity().getComponent(BodyComponent.class).setBoundsSize(this.projectile2, this.lastTemplate);
      this.createFixture(this.autoFlipEnabled);
   }
}
