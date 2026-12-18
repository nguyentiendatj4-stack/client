package com.tlnt.ui.window.charinfo;

import com.tlnt.engine.render.RenderContext;
import com.tlnt.model.player.PlayerStats;
import java.util.Locale;

public final class CombatPowerStatRow extends CharacterStatRow {
   public CharacterStatsPanel entityStats;

   public CombatPowerStatRow(CharacterStatsPanel statsPanel, RenderContext renderContext, String label) {
      super(renderContext, label);
      this.entityStats = statsPanel;
      this.nameLabel.setText("[#B84500]-" + label);
   }

   @Override
   public final String getStatValue(PlayerStats stats) {
      long cp = stats.getCombatPower();
      return "[#B84500]" + String.format(Locale.US, "%,d", cp).replace(',', '.');
   }
}
