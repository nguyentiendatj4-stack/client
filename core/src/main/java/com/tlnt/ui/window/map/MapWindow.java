package com.tlnt.ui.window.map;

import com.tlnt.engine.render.RenderContext;
import com.tlnt.model.worldmap.WorldMapPage;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.window.GamePanel;
import com.tlnt.ui.window.WindowType;
import com.tlnt.ui.window.action.TabbedWindow;
import com.tlnt.ui.window.map.panel.MapRegionPanel;

public final class MapWindow extends TabbedWindow {

   public MapWindow(RenderContext ctx) {
      super(ctx, WindowType.MINI_MAP_POPUP);
   }

   @Override
   public final void onOpen() {
      super.onOpen();
      // Silently refresh live World Boss alive status so map markers pulse for active bosses
      ServerPacketSender.getInstance().sendWorldBoss(0, 0);
      if (this.getTabCount() == 0) {
         for (WorldMapPage page : WorldMapPage.getPages()) {
            String tabTitle = "Bản đồ";
            this.addTab(tabTitle, "icon/985", new MapRegionPanel(super.renderContext, page));
         }
      }
      // Always re-center the World Map viewport onto the player's current location on open
      for (int i = 0; i < this.getPanels().size; i++) {
         GamePanel panel = this.getPanels().get(i);
         if (panel instanceof MapRegionPanel) {
            ((MapRegionPanel)panel).onWindowOpened();
         }
      }
   }

}
