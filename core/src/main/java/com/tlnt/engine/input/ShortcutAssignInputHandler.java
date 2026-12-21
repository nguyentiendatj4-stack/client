package com.tlnt.engine.input;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.tlnt.core.GameMain;
import com.tlnt.core.GameState;
import com.tlnt.core.Settings;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.hud.GameHud;
import com.tlnt.ui.hud.widget.HudSkillButton1;
import com.tlnt.ui.hud.widget.HudSkillButton3;
import com.tlnt.ui.hud.widget.MpPotionSlotButton;
import com.tlnt.ui.window.WindowType;

public final class ShortcutAssignInputHandler extends InputAdapter {
   private static final float TOUCH_PADDING = 28.0F;

   private static boolean isNearActor(Actor actor, Vector2 stageCoords) {
      if (actor == null) {
         return false;
      }
      Vector2 origin = actor.localToStageCoordinates(new Vector2(0.0F, 0.0F));
      return stageCoords.x >= origin.x - TOUCH_PADDING
         && stageCoords.x <= origin.x + actor.getWidth() + TOUCH_PADDING
         && stageCoords.y >= origin.y - TOUCH_PADDING
         && stageCoords.y <= origin.y + actor.getHeight() + TOUCH_PADDING;
   }

   @Override
   public final boolean touchDown(int screenX, int screenY, int pointer, int button) {
      GameHud hud = GameMain.instance != null && GameMain.instance.getLoginScreen() != null
         && GameMain.instance.getLoginScreen().debugScrollPane != null
         ? GameMain.instance.getLoginScreen().debugScrollPane.POOL2
         : null;
      if (Settings.assigningStaminaFoodSlot) {
         Stage stage = GameMain.instance.getLoginScreen().getStage();
         Vector2 stageCoords = new Vector2((float)screenX, (float)screenY);
         stage.screenToStageCoordinates(stageCoords);
         Actor hitActor = stage.hit(stageCoords.x, stageCoords.y, true);
         boolean assigned = false;
         if (hitActor instanceof HudSkillButton1) {
            ((HudSkillButton1)hitActor).activateSkill();
            assigned = true;
         } else if (hud != null && isNearActor(hud.hudSkillButton1, stageCoords)) {
            hud.hudSkillButton1.activateSkill();
            assigned = true;
         }

         Settings.assigningStaminaFoodSlot = false;
         if (!assigned) {
            GameMain.postFloatingMessage("Hãy chạm vào ô phím tắt đang nhấp nháy để gán!");
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.GENERIC_POPUP);
         }
         return true;
      } else if (Settings.assigningHpPotionSlot) {
         Stage hpStage = GameMain.instance.getLoginScreen().getStage();
         Vector2 hpStageCoords = new Vector2((float)screenX, (float)screenY);
         hpStage.screenToStageCoordinates(hpStageCoords);
         Actor hpHitActor = hpStage.hit(hpStageCoords.x, hpStageCoords.y, true);
         boolean assigned = false;
         if (hpHitActor instanceof HudSkillButton3 || (hud != null && isNearActor(hud.hudSkillButton3, hpStageCoords))) {
            HudSkillButton3.swapSkillFromInventory();
            assigned = true;
         }

         Settings.assigningHpPotionSlot = false;
         boolean needSecondTutorialSlot = assigned
            && GameState.tutorialState.questId == 2
            && GameState.tutorialState.currentStageIndex == 0
            && (hud == null || hud.mpPotionSlotButton == null || hud.mpPotionSlotButton.getItem() == null);
         if (!assigned) {
            GameMain.postFloatingMessage("Hãy chạm trực tiếp vào ô HP đang nhấp nháy để gán phím tắt!");
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.GENERIC_POPUP);
         } else if (needSecondTutorialSlot) {
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.GENERIC_POPUP);
         }
         return true;
      } else if (Settings.assigningMpPotionSlot) {
         Stage mpStage = GameMain.instance.getLoginScreen().getStage();
         Vector2 mpStageCoords = new Vector2((float)screenX, (float)screenY);
         mpStage.screenToStageCoordinates(mpStageCoords);
         Actor mpHitActor = mpStage.hit(mpStageCoords.x, mpStageCoords.y, true);
         boolean assigned = false;
         if (mpHitActor instanceof MpPotionSlotButton || (hud != null && isNearActor(hud.mpPotionSlotButton, mpStageCoords))) {
            MpPotionSlotButton.swapItemToSlot();
            assigned = true;
         }

         Settings.assigningMpPotionSlot = false;
         boolean needSecondTutorialSlot = assigned
            && GameState.tutorialState.questId == 2
            && GameState.tutorialState.currentStageIndex == 0
            && (hud == null || hud.hudSkillButton3 == null || hud.hudSkillButton3.skill == null);
         if (!assigned) {
            GameMain.postFloatingMessage("Hãy chạm trực tiếp vào ô MP đang nhấp nháy để gán phím tắt!");
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.GENERIC_POPUP);
         } else if (needSecondTutorialSlot) {
            GameMain.instance.getLoginScreen().debugScrollPane.showWindow(WindowType.GENERIC_POPUP);
         }
         return true;
      } else {
         return super.touchDown(screenX, screenY, pointer, button);
      }
   }

   @Override
   public final boolean keyDown(int keycode) {
      if (Settings.isCapturingKeybind) {
         Settings.keybindings[Settings.pendingKeybindIndex] = keycode;
         Settings.isCapturingKeybind = false;
         ServerPacketSender.getInstance().sendGameSettings();
         return true;
      } else {
         return super.keyDown(keycode);
      }
   }
}
