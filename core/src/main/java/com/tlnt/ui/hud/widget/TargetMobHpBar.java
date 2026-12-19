package com.tlnt.ui.hud.widget;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.tlnt.core.GameState;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.physics.EntityType;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.mob.MobData;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.RenderListener;
import com.tlnt.world.entity.mob.MobEntity;

public final class TargetMobHpBar extends ShapeButton implements RenderListener {
   public TextureAsset bgTexture;
   public TextureAsset hpBarTexture;
   public NinePatchAsset namePlateBg;
   public MobEntity targetMob;
   private MobEntity lastTargetMob;
   private float trailHpRatio = 1.0F;
   private final Color trailColor = new Color(1.0F, 0.88F, 0.48F, 0.90F);
   private final Color bossBorderColor = new Color(1.0F, 0.80F, 0.25F, 0.85F);
   private final Color shadowColor = new Color(0.06F, 0.03F, 0.01F, 0.88F);
   private final Color normalNameColor = Color.valueOf("FFF4CC");
   private final Color bossNameColor = Color.valueOf("FFE066");

   public TargetMobHpBar(RenderContext renderContext) {
      super(renderContext);
      this.bgTexture = TextureAsset.obtain("ui/9");
      this.hpBarTexture = TextureAsset.obtain("ui/8");
      this.namePlateBg = NinePatchAsset.obtain("ui/13", 16);
      this.setSize(400.0F, 30.0F);
      float posX = (float)WorldConfig.VIEWPORT_WIDTH / 2.0F;
      this.setPosition(posX, (float)(WorldConfig.VIEWPORT_HEIGHT - 120), 2);
   }

   @Override
   public final void draw(Batch batch, float parentAlpha) {
      if (this.targetMob != null) {
         // Subtle dark-lacquer nameplate pill behind mob name so text pops cleanly against bright sky
         float plateW = 280.0F;
         float plateH = 34.0F;
         super.renderContext.drawNinePatch(
            this.namePlateBg,
            this.getX() + (this.getWidth() - plateW) / 2.0F,
            this.getY() + this.getHeight() + 2.0F,
            plateW,
            plateH,
            Anchor.BOTTOM_LEFT
         );
         super.renderContext.drawTextureSized(this.bgTexture, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
         RenderContext ctx = super.renderContext;
         TextureAsset texture = this.hpBarTexture;
         float barX = this.getX() + 4.0F;
         float barY = this.getY() + 4.0F;
         Anchor anchor = Anchor.BOTTOM_LEFT;
         float barWidth = (float)this.hpBarTexture.getWidth();
         MobData mobData = this.targetMob.POOL2;
         float hpRatio = mobData.maxHp > 0 ? Math.max(0.0F, Math.min(1.0F, (float)this.targetMob.POOL2.currentHp / (float)mobData.maxHp)) : 0.0F;
         if (this.targetMob != this.lastTargetMob || hpRatio > this.trailHpRatio) {
            this.lastTargetMob = this.targetMob;
            this.trailHpRatio = hpRatio;
         } else if (this.trailHpRatio > hpRatio) {
            this.trailHpRatio = Math.max(hpRatio, this.trailHpRatio - Gdx.graphics.getDeltaTime() * 0.75F);
         }
         if (this.trailHpRatio > hpRatio + 0.004F) {
            ctx.getShapeDrawer().drawFilledRectangle(
               barX + 1.0F,
               barY + 1.0F,
               Math.max(0.0F, barWidth * this.trailHpRatio - 2.0F),
               Math.max(1.0F, (float)this.hpBarTexture.getHeight() - 2.0F),
               this.trailColor
            );
         }
         ctx.drawTextureCropped(
            texture,
            barX,
            barY,
            anchor,
            0,
            0,
            (int)(barWidth * hpRatio),
            this.hpBarTexture.getHeight()
         );
         boolean isBossOrElite = mobData.variantIndex >= 2;
         if (isBossOrElite) {
            ctx.getShapeDrawer().drawRectangle(this.getX() - 1.0F, this.getY() - 1.0F, this.getWidth() + 2.0F, this.getHeight() + 2.0F, this.bossBorderColor, 2.0F);
         }
         String hpStr = this.targetMob.POOL2.currentHp + "/" + this.targetMob.POOL2.maxHp;
         super.renderContext.drawText(FontManager.DEFAULT_FONT, hpStr, this.getX() + this.getWidth() / 2.0F + 1.5F, this.getY() + this.getHeight() / 2.0F + 0.5F, Anchor.CENTER, 16.0F, this.shadowColor);
         super.renderContext.drawText(FontManager.DEFAULT_FONT, hpStr, this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() / 2.0F + 2.0F, Anchor.CENTER, 16.0F, Color.WHITE);
         String mobLabel = (isBossOrElite ? "★ " : "") + "Lv." + this.targetMob.POOL2.level + " " + this.targetMob.POOL2.template.variants[this.targetMob.POOL2.variantIndex].displayName;
         super.renderContext.drawText(FontManager.DEFAULT_FONT, mobLabel, this.getX() + this.getWidth() / 2.0F + 1.5F, this.getY() + this.getHeight() + 17.5F, Anchor.CENTER, 19.0F, this.shadowColor);
         super.renderContext.drawText(FontManager.DEFAULT_FONT, mobLabel, this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() + 19.0F, Anchor.CENTER, 19.0F, isBossOrElite ? this.bossNameColor : this.normalNameColor);
      }
   }

   @Override
   public final void onRender(float delta) {
      int hasTarget;
      if ((
            this.targetMob = GameState.targetEntity != null && GameState.targetEntity.getEntityType() == EntityType.MOB
               ? (MobEntity)GameState.targetEntity
               : null
         )
         != null) {
         hasTarget = 1;
      } else {
         hasTarget = 0;
      }

      this.setVisible((hasTarget != 0));
   }

}
