package com.tlnt.screen.login.tutorial;

import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.model.item.Item;
import com.tlnt.screen.login.LoginScreen;
import com.tlnt.screen.login.scene.LoginSceneObject;
import com.tlnt.ui.window.action.ItemActionRegistry;
import com.tlnt.ui.window.action.NpcDialogPopupV2;
import com.tlnt.ui.window.action.TabbedWindow;
import com.tlnt.ui.window.character.CharacterWindow;
import com.tlnt.ui.window.character.panel.CharacterBagTab;
import com.tlnt.ui.window.iteminfo.ItemInfoPopup;
import com.tlnt.ui.window.reward.RewardPopup;

public final class TutorialEquipHpPotionStep extends LoginSceneObject {
   public TutorialEquipHpPotionStep(LoginScreen screen) {
      super(screen);
   }

   @Override
   public final void updateTarget() {
      com.tlnt.ui.hud.GameHud hud = super.loginScreen.debugScrollPane.POOL2;
      if (Settings.assigningHpPotionSlot) {
         super.targetTable = hud.hudSkillButton3;
         super.targetButton = hud.hudSkillButton3;
         return;
      }
      if (Settings.assigningMpPotionSlot) {
         super.targetTable = hud.mpPotionSlotButton;
         super.targetButton = hud.mpPotionSlotButton;
         return;
      }
      if (Settings.assigningStaminaFoodSlot) {
         super.targetTable = hud.hudSkillButton1;
         super.targetButton = hud.hudSkillButton1;
         return;
      }

      boolean hpBound = isSlotBoundWithType(hud.hudSkillButton3 != null ? hud.hudSkillButton3.skill : null, 21, 24);
      boolean mpBound = isSlotBoundWithType(hud.mpPotionSlotButton != null ? hud.mpPotionSlotButton.getItem() : null, 22, 25);

      CharacterWindow charWindow = super.loginScreen.debugScrollPane.findDialog(CharacterWindow.class);
      TabbedWindow.TabButton bagTab = charWindow.findTabButtonByPanelClass(CharacterBagTab.class);
      CharacterBagTab bagPanel = charWindow.findPanelByClass(CharacterBagTab.class);
      ItemInfoPopup itemPopup = super.loginScreen.debugScrollPane.findDialog(ItemInfoPopup.class);
      if (!charWindow.isVisible()) {
         super.targetTable = hud.targetPortrait;
         super.targetButton = hud.targetPortrait;
      } else if (!bagTab.isChecked()) {
         super.targetTable = bagTab;
         super.targetButton = bagTab;
      } else if (!hpBound) {
         if (itemPopup.isVisible()) {
            super.targetTable = itemPopup;
            Item hpItem = itemPopup.getCurrentItem();
            if (isSlotBoundWithType(hpItem, 21, 24)) {
               super.targetButton = itemPopup.findActionButton(ItemActionRegistry.BIND_SHORTCUT_ACTION);
            }
         } else {
            super.targetTable = charWindow;
            super.targetButton = bagPanel.inventoryGridPanel.findSlotByItemId(21, 24);
         }
      } else if (!mpBound) {
         if (itemPopup.isVisible()) {
            super.targetTable = itemPopup;
            Item mpItem = itemPopup.getCurrentItem();
            if (isSlotBoundWithType(mpItem, 22, 25)) {
               super.targetButton = itemPopup.findActionButton(ItemActionRegistry.BIND_SHORTCUT_ACTION);
            }
         } else {
            super.targetTable = charWindow;
            super.targetButton = bagPanel.inventoryGridPanel.findSlotByItemId(22, 25);
         }
      }
   }

   private static boolean isSlotBoundWithType(Item item, int typeA, int typeB) {
      if (item == null || item.template == null || item.template.type == null) {
         return false;
      }
      int id = item.template.type.id;
      return id == typeA || id == typeB;
   }

   @Override
   public final boolean isActive() {
      if (super.loginScreen.debugScrollPane.findDialog(RewardPopup.class).isVisible()) {
         return false;
      } else if (super.loginScreen.debugScrollPane.findDialog(NpcDialogPopupV2.class).isVisible()) {
         return false;
      } else if (GameState.tutorialState.questId == 2
         && GameState.tutorialState.currentStageIndex + 1 == 1) {
         return true;
      } else {
         return false;
      }
   }
}
