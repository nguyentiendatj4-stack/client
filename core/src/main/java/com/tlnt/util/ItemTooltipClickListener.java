package com.tlnt.util;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameMain;
import com.tlnt.model.item.Item;
import com.tlnt.ui.hud.itemslot.ItemSlotButton;
import com.tlnt.ui.window.action.ItemActionRegistry;
import com.tlnt.ui.window.action.OpenItemTooltipAction;
import com.tlnt.ui.window.iteminfo.ItemInfoPopup;

public final class ItemTooltipClickListener extends ClickListener {
   public com.tlnt.util.JsonUiBuilder builder;
   public com.tlnt.ui.hud.itemslot.ItemSlotButton itemSlot;
   public ItemTooltipClickListener(JsonUiBuilder builder, ItemSlotButton itemSlot) {
      super();
      this.builder = builder;
      this.itemSlot = itemSlot;
   }

   @Override
   public final void clicked(InputEvent event, float x, float y) {
      ItemInfoPopup popup = GameMain.instance.getLoginScreen().debugScrollPane.findDialog(ItemInfoPopup.class);
      ItemSlotButton slot = this.itemSlot;
      Item item = this.itemSlot != null ? this.itemSlot.getItem() : null;
      if (popup == null || item == null) {
         return;
      }
      OpenItemTooltipAction defaultAction = ItemActionRegistry.CLOSE_TOOLTIP_ACTION;
      ItemInfoPopup.ActionConfig[] actions = new ItemInfoPopup.ActionConfig[1];
      actions[0] = ItemActionRegistry.CLOSE_TOOLTIP_ACTION;
      popup.showItemWithActions(slot, item, defaultAction, actions);
   }
}
