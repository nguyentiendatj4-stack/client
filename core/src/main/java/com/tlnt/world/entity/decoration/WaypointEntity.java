package com.tlnt.world.entity.decoration;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.tlnt.core.audio.CollisionFilters;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.font.FontFactory;
import com.tlnt.engine.physics.BodyComponent;
import com.tlnt.engine.physics.BodyType;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.engine.physics.collider.BoxCollider;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.scene.GameObject;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.world.entity.player.PlayerEntity;

public final class WaypointEntity extends GameObject {
   public GlyphLayout POOL;
   public float owner = 30.0F;
   public BitmapFont target = FontFactory.scaleFont(FontManager.WORLD_TEXT_FONT, this.owner);
   public int POOL2;
   public String movementComponent;
   public float target2;
   public float colliderHeight;
   public boolean skeleton;
   public BodyComponent body;
   public BoxCollider collider;
   public final Rectangle bounds = new Rectangle();
   public final Vector3 unprojectTemp = new Vector3();
   private final Vector3 tmpMapMin = new Vector3();
   private final Vector3 tmpMapMax = new Vector3();
   private final Vector3 tmpTopPos = new Vector3();
   private final Vector3 tmpBottomPos = new Vector3();
   public final float[] renderData;
   public boolean pressed;
   public int touchPointer;
   public NinePatchAsset backgroundPatch;

   public WaypointEntity(LoginScreen screen, int waypointId, String label, float x, float y, float width, float height, boolean enabledFlag) {
      super(screen, EntityType.WAYPOINT);
      this.renderData = new float[5];
      this.touchPointer = -1;
      String patchName = "ui/13";
      this.backgroundPatch = NinePatchAsset.obtain(patchName, 20);
      this.POOL2 = waypointId;
      this.movementComponent = label;
      this.target2 = width;
      this.colliderHeight = height;
      this.skeleton = enabledFlag;
      this.teleportTo((x + width / 2.0F) / 100.0F, (y + height / 2.0F) / 100.0F);
      this.POOL = new GlyphLayout(this.target, this.movementComponent);
      this.setRenderOrder(2000000.0F);
   }

   @Override
   public final void onAwake() {
      this.body = new BodyComponent(BodyType.STATIC, this.getEntity()).setInitialPosition(this.getPosition());
      this.collider = new BoxCollider(this.target2 / 2.0F, this.colliderHeight / 2.0F, Vector2.Zero, this.getEntity());
      this.collider.setFilterData(CollisionFilters.WAYPOINT);
      this.collider.setSensor(true);
   }

   public final boolean onTouchDown(int screenX, int screenY, int pointer) {
      this.unprojectTemp.set((float)screenX, (float)screenY, 0.0F);
      this.getScreen().getUiViewport().unproject(this.unprojectTemp);
      if (this.bounds.contains(this.unprojectTemp.x, this.unprojectTemp.y)) {
         this.touchPointer = pointer;
         this.pressed = true;
         return true;
      } else {
         return false;
      }
   }

   public final boolean onTouchUp(int screenX, int screenY, int pointer) {
      if (pointer != this.touchPointer) {
         return false;
      } else {
         this.touchPointer = -1;
         this.pressed = false;
         this.unprojectTemp.set((float)screenX, (float)screenY, 0.0F);
         this.getScreen().getUiViewport().unproject(this.unprojectTemp);
         if (this.bounds.contains(this.unprojectTemp.x, this.unprojectTemp.y) && PlayerEntity.getInstance() != null) {
            PlayerEntity.getInstance().movementController.setMoveTarget(this.getPosition().x, this.getPosition().y, new WaypointArrivalCallback(this));
         }

         return true;
      }
   }

   @Override
   public final void render(RenderContext ctx) {
      float[] data = this.renderData;
      Rectangle rect = this.bounds;
      int cond;
      if (PlayerEntity.getInstance() != null && !(this.getPosition().dst(PlayerEntity.getInstance().getPosition()) > 6.5F)) {
         ctx.useWorldCamera();
         float scale = com.tlnt.core.HudLayoutConfig.waypointButtonScale;
         // Size in HUD logical coordinates (1920x1080) instead of dividing by world zoom so mobile phones
         // (zoom ~1.9) never shrink the portal button to an unreadable tiny pill!
         float fontSize = 28.0F * scale;
         float textRatio = fontSize / Math.max(1.0F, this.owner);
         float padX = 36.0F * scale;
         float padY = 24.0F * scale;
         float minW = 290.0F * scale;
         float minH = 88.0F * scale;
         float boxW = Math.max(this.POOL.width * textRatio + padX * 2.0F, minW);
         float boxH = Math.max(this.POOL.height * textRatio + padY * 2.0F, minH);

         float mapW = ((LoginScreen)this.getScreen()).editorViewport.getMapWidth();
         float mapH = ((LoginScreen)this.getScreen()).editorViewport.getMapHeight();
         Vector3 topPos = this.tmpMapMin.set(0.0F, 0.0F, 0.0F);
         Vector3 bottomRight = this.tmpMapMax.set(mapW / 100.0F, mapH / 100.0F, 0.0F);
         ctx.worldToHud(topPos);
         ctx.worldToHud(bottomRight);
         float minX = Math.max(0.0F, Math.min(topPos.x, bottomRight.x));
         float maxX = Math.min((float)com.tlnt.engine.WorldConfig.VIEWPORT_WIDTH, Math.max(topPos.x, bottomRight.x));
         float minY = Math.max(0.0F, Math.min(topPos.y, bottomRight.y));
         float maxY = Math.min((float)com.tlnt.engine.WorldConfig.VIEWPORT_HEIGHT, Math.max(topPos.y, bottomRight.y));
         topPos = this.tmpTopPos.set(this.getPosition().x, this.getPosition().y + this.body.getBoundsRect().height / 2.0F, 0.0F);
         Vector3 bottomPos = this.tmpBottomPos.set(this.getPosition().x, this.getPosition().y - this.body.getBoundsRect().height / 2.0F, 0.0F);
         ctx.worldToHud(topPos);
         ctx.worldToHud(bottomPos);
         float clampMinX = minX + boxW / 2.0F + 14.0F;
         float clampMaxX = maxX - boxW / 2.0F - 14.0F;
         float labelX = clampMinX <= clampMaxX ? MathUtils.clamp(topPos.x, clampMinX, clampMaxX) : (minX + maxX) * 0.5F;
         int fitsAbove = topPos.y + boxH + 14.0F <= maxY ? 1 : 0;
         int fitsBelow = bottomPos.y - boxH - 14.0F >= minY ? 1 : 0;
         float labelY;
         if (fitsAbove == 0 && fitsBelow != 0) {
            float lo = minY + boxH + 14.0F;
            float hi = maxY - 14.0F;
            labelY = (lo <= hi ? MathUtils.clamp(bottomPos.y, lo, hi) : (minY + maxY) * 0.5F) - boxH / 2.0F;
         } else {
            float lo = minY + 14.0F;
            float hi = maxY - boxH - 14.0F;
            labelY = (lo <= hi ? MathUtils.clamp(topPos.y, lo, hi) : (minY + maxY) * 0.5F) + boxH / 2.0F;
         }

         // Generous +10px touch padding on all sides for reliable thumb taps on phones
         float hitPad = 10.0F;
         rect.set(labelX - boxW / 2.0F - hitPad, labelY - boxH / 2.0F - hitPad, boxW + hitPad * 2.0F, boxH + hitPad * 2.0F);
         data[0] = labelX;
         data[1] = labelY;
         data[2] = boxW;
         data[3] = boxH;
         data[4] = fontSize;
         ctx.usePreviousCamera();
         cond = 1;
      } else {
         rect.set(0.0F, 0.0F, 0.0F, 0.0F);
         cond = 0;
      }

      if (cond != 0) {
         float drawX = this.renderData[0];
         float drawY = this.renderData[1];
         float drawW = this.renderData[2];
         float drawH = this.renderData[3];
         float drawFontSize = this.renderData[4];
         ctx.useHudCamera();
         if (this.pressed) {
            drawW -= 6.0F;
            drawH -= 6.0F;
         }

         ctx.drawNinePatch(this.backgroundPatch, drawX, drawY, drawW, drawH, Anchor.CENTER);
         ctx.drawTextRgba(FontManager.DEFAULT_FONT, this.movementComponent, drawX + 1.5F, drawY - 1.5F, Anchor.CENTER, drawFontSize, 0.14F, 0.06F, 0.02F, 0.85F);
         ctx.drawText(FontManager.DEFAULT_FONT, this.movementComponent, drawX, drawY, Anchor.CENTER, drawFontSize, Color.WHITE);
         ctx.usePreviousCamera();
      }
   }

   public final boolean containsPoint(float x, float y) {
      return ((this.body == null ? 0 : (this.body.getBoundsRect().contains(x, y) ? 1 : 0)) != 0);
   }

   public final boolean containsVector(Vector2 point) {
      return this.containsPoint(point.x, point.y);
   }

   @Override
   public final void dispose() {
      this.movementComponent = null;
      this.body = null;
      this.collider = null;
   }

}
