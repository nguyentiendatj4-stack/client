package com.tlnt.world.entity.mapitem;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.tlnt.core.audio.CollisionFilters;
import com.tlnt.engine.physics.BodyComponent;
import com.tlnt.engine.physics.BodyType;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.engine.physics.collider.CircleCollider;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.mapitem.MapItemData;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.util.GameUtils;
import com.tlnt.world.effect.TargetMarkerEffect;
import com.tlnt.world.entity.WorldEntity;
import com.tlnt.world.entity.mapitem.component.ItemPullController;
import com.tlnt.world.label.SelectionMarker;
import com.tlnt.world.skeleton.OverlayStackComponent;

public final class MapItemEntity extends WorldEntity {
   public MapItemData POOL2 = new MapItemData();
   public BodyComponent skeleton;
   public CircleCollider owner;
   public ItemPullController POOL;
   public TargetMarkerEffect target;
   public OverlayStackComponent movementComponent;

   public MapItemEntity(LoginScreen screen, int id, float x, float y) {
      super(screen, 0, EntityType.ITEM_MAP);
      this.teleportTo(0.0F, 0.0F);
      this.setRenderOrder(8000000.0F);
   }

   @Override
   public final void onAwake() {
      super.onAwake();
      this.skeleton = new BodyComponent(BodyType.DYNAMIC, this.getEntity()).setInitialPosition(this.getPosition());
      this.owner = new CircleCollider(new Vector2(0.0F, 25.0F), 25.0F, this.getEntity());
      this.owner.setFilterData(CollisionFilters.MAP_ITEM);
      this.POOL = new ItemPullController(this);
      this.target = new TargetMarkerEffect(this);
      this.movementComponent = new OverlayStackComponent(this);
      this.movementComponent.addOverlay(new SelectionMarker(this));
   }

   private final Color tmpBeamInner = new Color();
   private final Color tmpBeamOuter = new Color();
   private boolean playedRaritySfx;
   private static long lastEpicDropSfxMs = 0L;

   /** 5-tier LGLV item rarity: 0=Trắng, 1=Lục, 2=Lam, 3=Tím, 4=Vàng-Đỏ Huyền Thoại. */
   public int getRarityTier() {
      if (this.POOL2 == null || this.POOL2.itemTemplate == null) {
         return 0;
      }
      com.tlnt.model.item.ItemTemplate t = this.POOL2.itemTemplate;
      String nm = t.name == null ? "" : t.name.toLowerCase();
      if (t.requiredLevel >= 60
            || nm.contains("thần") || nm.contains("thánh") || nm.contains("hoàng kim")
            || nm.contains("chí tôn") || nm.contains("truyền thuyết") || nm.contains("hùng vương")
            || nm.contains("lam thạch") || nm.contains("kim cương") || nm.contains("rương vàng")
            || nm.contains("phượng") || nm.contains("long ")) {
         return 4;
      }
      if (t.requiredLevel >= 40
            || nm.contains("tím") || nm.contains("sử thi") || nm.contains("cổ ")
            || nm.contains("linh thú") || nm.contains("cường hóa") || nm.contains("bùa")
            || nm.contains("rương") || nm.contains("ngọc") || nm.contains("ấn ")) {
         return 3;
      }
      if (t.requiredLevel >= 20
            || (t.type != null && t.type.id >= 1 && t.type.id <= 18)) {
         return 2;
      }
      if (t.requiredLevel >= 10 || nm.contains("đá") || nm.contains("thảo") || nm.contains("tinh")) {
         return 1;
      }
      return 0;
   }

   public static void fillRarityRgb(int tier, Color out) {
      switch (tier) {
         case 4: out.set(1.0F, 0.72F, 0.14F, 1.0F); break; // Vàng-Đỏ Huyền Thoại
         case 3: out.set(0.78F, 0.36F, 1.0F, 1.0F); break; // Tím Sử Thi
         case 2: out.set(0.24F, 0.78F, 1.0F, 1.0F); break; // Lam Quý Hiếm
         case 1: out.set(0.30F, 0.92F, 0.48F, 1.0F); break; // Lục Tinh Chế
         default: out.set(0.95F, 0.96F, 1.0F, 1.0F); break; // Trắng Phổ Thông
      }
   }

   @Override
   public final void render(RenderContext ctx) {
      if (this.POOL2.itemTemplate != null) {
         int tier = this.getRarityTier();
         if (tier >= 3 && !this.playedRaritySfx) {
            this.playedRaritySfx = true;
            long now = System.currentTimeMillis();
            if (now - lastEpicDropSfxMs >= 350L) {
               lastEpicDropSfxMs = now;
               com.tlnt.core.audio.AudioManager.playSound("lglv_loot_epic");
            }
         }
         fillRarityRgb(tier, this.tmpBeamInner);
         float x = this.getPosition().x;
         float y = this.getPosition().y;
         float time = (float)(System.currentTimeMillis() % 100000L) * 0.001F;
         float bob = (float)Math.sin(time * 3.8F + x * 2.1F) * 0.06F;

         com.tlnt.thirdparty.shapedrawer.ShapeDrawer sd = ctx.getShapeDrawer();
         if (sd != null && tier >= 1) {
            // 1. Pulsing rarity ground aura ellipse
            float pulse = 0.85F + 0.15F * (float)Math.sin(time * 4.5F + x);
            float groundRx = (0.34F + tier * 0.09F) * pulse;
            float groundRy = groundRx * 0.30F;
            this.tmpBeamOuter.set(this.tmpBeamInner.r, this.tmpBeamInner.g, this.tmpBeamInner.b, 0.04F);
            this.tmpBeamInner.a = 0.42F + tier * 0.08F;
            sd.drawFilledEllipse(x, y + 0.05F, groundRx, groundRy, 0.0F, this.tmpBeamInner.toFloatBits(), this.tmpBeamOuter.toFloatBits());

            // 2. Vertical glowing loot light pillar (taller & richer for higher rarity tiers!)
            float pillarH = 1.35F + tier * 0.62F;
            float outerW = 0.24F + tier * 0.065F;
            float coreW = outerW * 0.38F;
            this.tmpBeamOuter.set(this.tmpBeamInner.r, this.tmpBeamInner.g, this.tmpBeamInner.b, (0.14F + tier * 0.045F) * pulse);
            sd.drawFilledRectangle(x - outerW * 0.5F, y + 0.04F, outerW, pillarH, this.tmpBeamOuter);
            // Bright tapered inner core shaft
            this.tmpBeamOuter.set(
               Math.min(1.0F, this.tmpBeamInner.r + 0.32F),
               Math.min(1.0F, this.tmpBeamInner.g + 0.32F),
               Math.min(1.0F, this.tmpBeamInner.b + 0.32F),
               (0.30F + tier * 0.08F) * pulse
            );
            sd.drawFilledRectangle(x - coreW * 0.5F, y + 0.04F, coreW, pillarH * 0.88F, this.tmpBeamOuter);

            // 3. Rising glowing loot sparkles inside the beam (tier >= 2)
            int sparks = tier >= 3 ? 3 : 2;
            for (int s = 0; s < sparks; s++) {
               float phase = (time * (0.65F + s * 0.17F) + s * 0.33F + x * 0.4F) % 1.0F;
               float sy = y + 0.12F + phase * (pillarH * 0.90F);
               float sx = x + (float)Math.sin(phase * 6.283F + s * 2.1F) * (outerW * 0.65F);
               float sa = (1.0F - Math.abs(phase * 2.0F - 1.0F)) * 0.90F;
               this.tmpBeamOuter.set(1.0F, 0.98F, 0.88F, sa);
               sd.drawFilledCircle(sx, sy, 0.045F + tier * 0.008F, this.tmpBeamOuter);
            }
            sd.setColor(Color.WHITE);
         }

         fillRarityRgb(tier, this.tmpBeamInner);
         this.tmpBeamInner.a = 0.92F;
         ctx.setBatchColor(this.tmpBeamInner);
         ctx.drawTextureFit(
            TextureAsset.obtain("ui/186"),
            x,
            y + bob + this.getHeight() / 2.0F,
            this.getWidth() * 100.0F * GameUtils.oscillate(0.5F, 1.75F + tier * 0.15F, 2.25F + tier * 0.18F),
            this.getHeight() * 100.0F * GameUtils.oscillate(0.5F, 1.75F + tier * 0.15F, 2.25F + tier * 0.18F),
            Anchor.CENTER
         );
         ctx.resetBatchColor();
         ctx.drawTextureFit(
            TextureAsset.obtain(this.POOL2.itemTemplate.iconPath),
            x,
            y + bob,
            this.getWidth() * 100.0F,
            this.getHeight() * 100.0F,
            Anchor.BOTTOM_CENTER
         );
      }
   }

   @Override
   public final float getWidth() {
      return this.owner.getRadius() * 2.0F;
   }

   @Override
   public final float getHeight() {
      return this.owner.getRadius() * 2.0F;
   }

   @Override
   public final boolean containsPoint(Vector2 point) {
      return super.containsPoint(point);
   }

   @Override
   public final void dispose() {
   }

}
