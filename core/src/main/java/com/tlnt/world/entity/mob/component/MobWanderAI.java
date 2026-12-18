package com.tlnt.world.entity.mob.component;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.Array;
import com.tlnt.engine.physics.BaseComponent;
import com.tlnt.engine.physics.Direction;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.util.GameUtils;
import com.tlnt.world.entity.decoration.LglvTerrainComponent;
import com.tlnt.world.entity.decoration.WorldMapEntity;
import com.tlnt.world.entity.mob.MobEntity;

public final class MobWanderAI extends BaseComponent {
   public MobEntity speed;
   public Vector2 projectile = new Vector2(-1.0F, -1.0F);
   public boolean active;
   public float autoFlipEnabled;
   public float projectile2;
   public float lastTemplate = 4.0F;
   public Vector2[] rayCastPoints;
   private float platMinX = Float.NaN;
   private float platMaxX = Float.NaN;
   private float platSurfaceY = Float.NaN;
   private int cachedMapId = -1;
   private float cachedSpawnX = Float.NaN;
   private float cachedSpawnY = Float.NaN;

   public MobWanderAI(MobEntity mob) {
      super(mob.getEntity());
      Vector2[] points = new Vector2[2];
      points[0] = new Vector2();
      points[1] = new Vector2();
      this.rayCastPoints = points;
      this.speed = mob;
   }

   @Override
   public final void update(float delta) {
      if (!this.speed.isDead()) {
         float stepDelta = Math.min(Math.max(delta, 0.0F), 0.05F);
         int stateFlag;
         if (!this.speed.getAnimationState().allowsMovement) {
            stateFlag = 0;
         } else if (this.speed.stunEffect.projectile2) {
            stateFlag = 0;
         } else {
            stateFlag = 1;
         }

         if (stateFlag != 0) {
            if (this.active) {
               this.projectile2 += stepDelta;
               if (this.projectile2 >= this.autoFlipEnabled) {
                  this.active = false;
               }
               if (this.speed.getAnimationState() == com.tlnt.engine.physics.AnimationState.MOB_MOVE) {
                  this.speed.setAnimationState(com.tlnt.engine.physics.AnimationState.MOB_IDLE);
               }

               return;
            }

            if (this.speed.POOL2 == null || this.speed.POOL2.template == null) {
               return;
            }

            int wanderType = this.speed.POOL2.template.wanderType;
            if (wanderType == 3 || this.speed.POOL2.template.wanderRange <= 0) {
               return; // stationary mob (e.g. scarecrow, hive, coconut, flower)
            }

            int randomWander = (wanderType == 2) ? 1 : 0;
            if (randomWander == 0) {
               this.ensurePlatformBounds();
            }

            label75:
            if (randomWander == 0) {
               if (!this.isBlockedByTerrain()) {
                  float mobH = this.speed.getHeight();
                  if (mobH <= 0.01F) {
                     break label75; // wait until skeleton bounds load instead of misfiring a zero-height raycast
                  }
                  Vector2 pos = this.speed.getPosition();
                  this.rayCastPoints[0].set(pos.x, pos.y + mobH / 2.0F);
                  this.rayCastPoints[1]
                     .set(pos.x + (this.speed.getWidth() / 2.0F + 0.02F) * this.speed.getDirection().vector.x, pos.y - 0.15F);
                  boolean[] edgeHitArr = new boolean[1];
                  edgeHitArr[0] = false;
                  boolean[] edgeHit = edgeHitArr;
                  World box2dWorld = this.speed.getScreen().getPhysicsWorld().getBox2dWorld();
                  MobEdgeRayCallback edgeCallback = new MobEdgeRayCallback(this, edgeHit);
                  box2dWorld.rayCast(edgeCallback, this.rayCastPoints[0], this.rayCastPoints[1]);
                  if (edgeHit[0]) {
                     break label75;
                  }
               }

               this.projectile.set(-1.0F, -1.0F);
            } else if (this.isBlockedByTerrain()) {
               this.projectile.set(-1.0F, -1.0F);
            }

            if (this.projectile.epsilonEquals(-1.0F, -1.0F)) {
               float coord = this.speed.getPosition().x;
               float spawnX = this.speed.POOL2.spawnPosition.x;
               float wanderRange = (float)this.speed.POOL2.template.wanderRange / 100.0F;
               if (randomWander == 0) {
                  float targetY = Float.isNaN(this.platSurfaceY) ? this.speed.POOL2.spawnPosition.y : this.platSurfaceY;
                  float minX = spawnX - wanderRange;
                  float maxX = spawnX + wanderRange;
                  if (!Float.isNaN(this.platMinX) && !Float.isNaN(this.platMaxX)) {
                     float margin = Math.min(Math.max(0.25F, this.speed.getWidth() * 0.35F), (this.platMaxX - this.platMinX) * 0.35F);
                     float safeMin = this.platMinX + margin;
                     float safeMax = this.platMaxX - margin;
                     if (safeMin <= safeMax) {
                        minX = Math.max(minX, safeMin);
                        maxX = Math.min(maxX, safeMax);
                     } else {
                        minX = spawnX;
                        maxX = spawnX;
                     }
                  }
                  if (minX >= maxX - 0.05F) {
                     this.startWaitPause();
                     return;
                  }
                  float targetX = (coord < (minX + maxX) * 0.5F) ? maxX : minX;
                  this.projectile.set(targetX, targetY);
               } else {
                  float centerX = this.speed.POOL2.spawnPosition.x;
                  coord = this.speed.POOL2.spawnPosition.y;
                  float rangeY = wanderRange * 0.5F;
                  float radiusFactor = (float)Math.pow((double)GameUtils.randomFloat01(), (double)(1.0F / this.lastTemplate));
                  float angleRad = (float)((double)GameUtils.randomFloat01() * Math.PI * 2.0);
                  float targetX = centerX + wanderRange * radiusFactor * (float)Math.cos((double)angleRad);
                  coord += rangeY * radiusFactor * (float)Math.sin((double)angleRad);
                  this.projectile.set(targetX, coord);
               }
            }

            Vector2 curPos = this.speed.getPosition();
            Vector2 moveVec;
            float distance = (moveVec = this.projectile.cpy().sub(curPos)).len();
            if (distance < 0.001F || moveVec.nor().scl(this.speed.POOL2.template.variants[this.speed.POOL2.variantIndex].moveSpeed).scl(stepDelta).len() > distance) {
               this.projectile.set(-1.0F, -1.0F);
               if (GameUtils.rollChance(5, 100)) {
                  this.startWaitPause();
               }

               return;
            }

            if (this.speed.target.projectile2 || this.speed.movementComponent.projectile2) {
               moveVec.scl(0.0F);
            }

            float nextX = curPos.x + moveVec.x;
            float nextY = curPos.y + moveVec.y;
            if (randomWander == 0) {
               if (!Float.isNaN(this.platSurfaceY)) {
                  nextY = this.platSurfaceY;
               }
               if (!Float.isNaN(this.platMinX) && !Float.isNaN(this.platMaxX)) {
                  float margin = Math.min(Math.max(0.25F, this.speed.getWidth() * 0.35F), (this.platMaxX - this.platMinX) * 0.35F);
                  float safeMin = this.platMinX + margin;
                  float safeMax = this.platMaxX - margin;
                  if (safeMin <= safeMax) {
                     if (nextX < safeMin) {
                        nextX = safeMin;
                        this.projectile.set(-1.0F, -1.0F);
                     } else if (nextX > safeMax) {
                        nextX = safeMax;
                        this.projectile.set(-1.0F, -1.0F);
                     }
                  }
               }
            }

            this.speed.teleportTo(nextX, nextY);
            if (moveVec.x != 0.0F && this.speed.getAnimationState().allowsMovement) {
               this.speed.setDirection(moveVec.x < 0.0F ? Direction.LEFT : Direction.RIGHT);
               if (this.speed.getAnimationState() == com.tlnt.engine.physics.AnimationState.MOB_IDLE) {
                  this.speed.setAnimationState(com.tlnt.engine.physics.AnimationState.MOB_MOVE);
               }
            }

            return;
         }
      }
   }

   private void ensurePlatformBounds() {
      if (!(this.speed.getScreen() instanceof LoginScreen)) {
         return;
      }
      WorldMapEntity map = ((LoginScreen)this.speed.getScreen()).editorViewport;
      if (map == null || map.terrainBlocks == null || map.terrainBlocks.size == 0) {
         return;
      }
      int mapId = map.getId();
      float sx = this.speed.POOL2.spawnPosition.x;
      float sy = this.speed.POOL2.spawnPosition.y;
      if (mapId == this.cachedMapId && sx == this.cachedSpawnX && sy == this.cachedSpawnY && !Float.isNaN(this.platMinX)) {
         return;
      }
      this.cachedMapId = mapId;
      this.cachedSpawnX = sx;
      this.cachedSpawnY = sy;
      this.platMinX = Float.NaN;
      this.platMaxX = Float.NaN;
      this.platSurfaceY = sy;

      float sxPx = sx * 100.0F;
      float syPx = sy * 100.0F;
      float mapW = map.getMapWidth();
      float mapH = map.getMapHeight();
      Array<LglvTerrainComponent.TerrainBlock> blocks = map.terrainBlocks;

      float bestDiff = Float.MAX_VALUE;
      float seedMinX = Float.NaN;
      float seedMaxX = Float.NaN;
      float seedY = syPx;
      for (int i = 0; i < blocks.size; i++) {
         LglvTerrainComponent.TerrainBlock b = blocks.get(i);
         if (b.w <= 8.0F || (mapH > 100.0F && b.h >= mapH - 12.0F)) {
            continue;
         }
         if (!b.oneWay && b.h <= 4.0F) {
            continue;
         }
         float topY = b.y + b.h;
         float diff = Math.abs(topY - syPx);
         if (sxPx >= b.x - 8.0F && sxPx <= b.x + b.w + 8.0F && diff <= 30.0F && diff < bestDiff) {
            bestDiff = diff;
            seedMinX = b.x;
            seedMaxX = b.x + b.w;
            seedY = topY;
         }
      }
      if (Float.isNaN(seedMinX)) {
         return;
      }

      // Expand to any adjacent/overlapping terrain blocks at the same walkable elevation
      boolean expanded = true;
      while (expanded) {
         expanded = false;
         for (int i = 0; i < blocks.size; i++) {
            LglvTerrainComponent.TerrainBlock b = blocks.get(i);
            if (b.w <= 8.0F || (mapH > 100.0F && b.h >= mapH - 12.0F)) {
               continue;
            }
            if (!b.oneWay && b.h <= 4.0F) {
               continue;
            }
            float topY = b.y + b.h;
            if (Math.abs(topY - seedY) <= 12.0F && b.x <= seedMaxX + 8.0F && b.x + b.w >= seedMinX - 8.0F) {
               if (b.x < seedMinX) {
                  seedMinX = b.x;
                  expanded = true;
               }
               if (b.x + b.w > seedMaxX) {
                  seedMaxX = b.x + b.w;
                  expanded = true;
               }
            }
         }
      }
      if (mapW > 100.0F) {
         seedMinX = Math.max(0.0F, seedMinX);
         seedMaxX = Math.min(mapW, seedMaxX);
      }
      this.platMinX = seedMinX / 100.0F;
      this.platMaxX = seedMaxX / 100.0F;
      this.platSurfaceY = seedY / 100.0F;
   }

   public final void startWaitPause() {
      this.projectile2 = 0.0F;
      this.autoFlipEnabled = GameUtils.randomFloat(1.0F, 5.0F);
      this.active = true;
      if (this.speed.getAnimationState() == com.tlnt.engine.physics.AnimationState.MOB_MOVE) {
         this.speed.setAnimationState(com.tlnt.engine.physics.AnimationState.MOB_IDLE);
      }
   }

   public boolean isBlockedByTerrain() {
      if (this.speed.getWidth() != 0.0F && this.speed.getHeight() != 0.0F) {
         Vector2 pos = this.speed.getPosition();
         boolean[] hitArr = new boolean[1];
         hitArr[0] = false;
         boolean[] hit = hitArr;
         this.rayCastPoints[0].set(pos.x, pos.y);
         this.rayCastPoints[1].set(pos.x + this.speed.getWidth() / 2.0F * this.speed.getDirection().vector.x, pos.y);
         this.speed
            .getScreen()
            .getPhysicsWorld()
            .getBox2dWorld()
            .rayCast(
               new MobTerrainRayCallback(this, hit),
               this.rayCastPoints[0],
               this.rayCastPoints[1]
            );
         return hit[0];
      } else {
         return false;
      }
   }

   @Override
   public final void render(RenderContext ctx) {
   }
}
