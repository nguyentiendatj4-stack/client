package com.tlnt.ui.window.controls.panel;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.Settings;
import com.tlnt.net.task.ServerPacketSender;

public final class AutoAvoidPlayerAndBossClickListener extends ClickListener {
   public com.tlnt.ui.window.controls.panel.AutoPlaySettingsPanel panel;
   public AutoAvoidPlayerAndBossClickListener(AutoPlaySettingsPanel panel) {
      super();
      this.panel = panel;
   }

   @Override
   public final void clicked(InputEvent event, float x, float y) {
      // Checkbox label is "Tự động đánh Boss": checked -> attack bosses (autoIgnorePlayersAndBosses = false).
      Settings.autoIgnorePlayersAndBosses = !this.panel.noAttackPlayersCheckbox.isChecked();
      com.tlnt.world.entity.player.PlayerEntity local = com.tlnt.world.entity.player.PlayerEntity.getInstance();
      if (local != null && local.autoTargetController != null && local.autoTargetController.projectile
         && com.tlnt.core.GameState.targetEntity != null
         && !local.autoTargetController.isValidAutoTarget(com.tlnt.core.GameState.targetEntity)) {
         com.tlnt.core.GameState.setTargetEntity(null);
      }
      ServerPacketSender.getInstance().sendGameSettings();
   }
}
