package com.tlnt.ui.window.action;

import com.tlnt.model.item.Item;
import com.tlnt.net.task.ServerPacketSender;

public final class CraftItemQuantityCallback implements QuantityInputDialog.InputCallback {
   public com.tlnt.ui.window.action.CraftItemAction craftItemAction;
   public com.tlnt.model.item.Item item;
   public CraftItemQuantityCallback(CraftItemAction action, Item item) {
      super();
      this.craftItemAction = action;
      this.item = item;
   }

   @Override
   public final void onInputConfirmed(String text) {
      int quantity = 1;

      try {
         quantity = Integer.parseInt(text == null ? "" : text.trim());
      } catch (Exception e) {
      }

      if (quantity <= 0) {
         quantity = 1;
      } else if (quantity > this.item.quantity) {
         quantity = this.item.quantity;
      }

      if (quantity > 0) {
         ServerPacketSender.getInstance().sendCraftItem(this.item.slotIndex, quantity);
      }
   }
}
