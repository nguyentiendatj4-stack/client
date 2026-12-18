package com.tlnt.world.entity.mapitem.component;

import com.badlogic.gdx.math.Vector2;
import com.tlnt.core.GameState;
import com.tlnt.core.factory.MapItemFactory;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.world.entity.mapitem.MapItemEntity;
import com.tlnt.world.entity.player.PlayerEntity;

public final class ItemPullController extends BaseComponent {
   public float projectile = 10.0F;
   public PlayerEntity speed;
   public MapItemEntity active;

   public ItemPullController(MapItemEntity mapItem) {
      super(mapItem.getEntity());
      this.active = mapItem;
   }

   public final void startPull(PlayerEntity player) {
      this.speed = player;
      this.active.setSensorEnabled(true);
      this.active.skeleton.getBody().setGravityScale(0.0F);
   }

   @Override
   public final void update(float delta) {
      if (this.speed != null) {
         Vector2 toPlayer;
         float distance = (toPlayer = this.speed.getCenterPosition().cpy().sub(this.active.getPosition())).len();
         if (toPlayer.nor().scl(this.projectile).scl(delta).len() > distance) {
            PlayerEntity picker = this.speed;
            int tier = this.active.getRarityTier();
            String itemName = (this.active.POOL2 != null && this.active.POOL2.itemTemplate != null)
                  ? this.active.POOL2.itemTemplate.name : null;
            this.speed = null;
            this.active.setSensorEnabled(false);
            this.active.skeleton.getBody().setGravityScale(1.0F);
            GameState.mapItems.removeValue(this.active, true);
            MapItemFactory.freeMapItem(this.active);
            // Luminous pickup sparkle burst + rare item floating pickup toast!
            if (picker != null && picker.isLocalPlayer() && tier >= 1) {
               com.badlogic.gdx.graphics.Color c = new com.badlogic.gdx.graphics.Color();
               MapItemEntity.fillRarityRgb(tier, c);
               com.tlnt.world.groundeffect.ElementalBurstEffect.spawn(
                  "skeletons/vfxs/hit_effect", tier >= 3 ? "hit5" : "hit1",
                  picker.getCenterPosition().x, picker.getCenterPosition().y,
                  picker.getDirection(), tier >= 3 ? 0.20F : 0.14F, c
               );
               if (itemName != null && !itemName.isEmpty() && tier >= 2) {
                  com.tlnt.world.entity.combattext.FloatingCombatText ft =
                        com.tlnt.world.entity.combattext.FloatingCombatText.POOL2.obtain();
                  ft.init("+" + itemName, com.tlnt.world.entity.combattext.FloatingCombatText.CombatTextType.MISS,
                        picker.getCenterPosition().cpy().add(0.0F, 0.55F));
                  ft.target2 = c;
               }
            }
         } else {
            this.active.setWorldPosition(this.active.getPosition().add(toPlayer));
         }
      }
   }
}
