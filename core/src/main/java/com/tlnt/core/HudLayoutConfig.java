package com.tlnt.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.tlnt.util.FileStorage;

/**
 * Optional OTA HUD & UI layout overrides loaded from {@code config/hud_layout.json} inside DataGame.
 * Lets the server tweak HUD shortcut positions, joystick offsets, FPS overlay placement, or recharge
 * icon sizing via a tiny DataGame patch without rebuilding PC/Android/iOS client binaries.
 */
public final class HudLayoutConfig {
   public static volatile float rightClusterOffsetX = 0.0F;
   public static volatile float rightClusterOffsetY = 0.0F;
   public static volatile float rightClusterOffsetXIos = 0.0F;
   public static volatile float rightClusterOffsetYIos = 0.0F;

   public static volatile float joystickOffsetX = 0.0F;
   public static volatile float joystickOffsetY = 0.0F;
   public static volatile float joystickOffsetXIos = 0.0F;
   public static volatile float joystickOffsetYIos = 0.0F;

   public static volatile float chatNotifOffsetX = 0.0F;
   public static volatile float chatNotifOffsetY = 0.0F;
   public static volatile float chatNotifOffsetXIos = 0.0F;
   public static volatile float chatNotifOffsetYIos = 0.0F;

   public static volatile float fpsInfoOffsetX = 0.0F;
   public static volatile float fpsInfoOffsetY = 0.0F;
   public static volatile float fpsInfoOffsetXIos = 0.0F;
   public static volatile float fpsInfoOffsetYIos = 0.0F;

   public static volatile float rechargeIconSize = 110.0F;
   public static volatile float waypointButtonScale = 1.0F;

   private HudLayoutConfig() {
   }

   public static float rightOffsetX(boolean isIOS) {
      return isIOS ? rightClusterOffsetXIos : rightClusterOffsetX;
   }

   public static float rightOffsetY(boolean isIOS) {
      return isIOS ? rightClusterOffsetYIos : rightClusterOffsetY;
   }

   public static float joyOffsetX(boolean isIOS) {
      return isIOS ? joystickOffsetXIos : joystickOffsetX;
   }

   public static float joyOffsetY(boolean isIOS) {
      return isIOS ? joystickOffsetYIos : joystickOffsetY;
   }

   public static float chatOffsetX(boolean isIOS) {
      return isIOS ? chatNotifOffsetXIos : chatNotifOffsetX;
   }

   public static float chatOffsetY(boolean isIOS) {
      return isIOS ? chatNotifOffsetYIos : chatNotifOffsetY;
   }

   public static float fpsOffsetX(boolean isIOS) {
      return isIOS ? fpsInfoOffsetXIos : fpsInfoOffsetX;
   }

   public static float fpsOffsetY(boolean isIOS) {
      return isIOS ? fpsInfoOffsetYIos : fpsInfoOffsetY;
   }

   public static void reload() {
      // Reset to built-in defaults first so removing a field reverts cleanly.
      rightClusterOffsetX = 0.0F;
      rightClusterOffsetY = 0.0F;
      rightClusterOffsetXIos = 0.0F;
      rightClusterOffsetYIos = 0.0F;
      joystickOffsetX = 0.0F;
      joystickOffsetY = 0.0F;
      joystickOffsetXIos = 0.0F;
      joystickOffsetYIos = 0.0F;
      chatNotifOffsetX = 0.0F;
      chatNotifOffsetY = 0.0F;
      chatNotifOffsetXIos = 0.0F;
      chatNotifOffsetYIos = 0.0F;
      fpsInfoOffsetX = 0.0F;
      fpsInfoOffsetY = 0.0F;
      fpsInfoOffsetXIos = 0.0F;
      fpsInfoOffsetYIos = 0.0F;
      rechargeIconSize = 110.0F;
      waypointButtonScale = 1.0F;

      try {
         FileHandle file = FileStorage.getExternalFile("config/hud_layout.json");
         if (file == null || !file.exists()) {
            return;
         }
         JsonValue root = new JsonReader().parse(file.readString("UTF-8"));
         if (root == null) {
            return;
         }
         rightClusterOffsetX = root.getFloat("rightClusterOffsetX", 0.0F);
         rightClusterOffsetY = root.getFloat("rightClusterOffsetY", 0.0F);
         rightClusterOffsetXIos = root.getFloat("rightClusterOffsetXIos", rightClusterOffsetX);
         rightClusterOffsetYIos = root.getFloat("rightClusterOffsetYIos", rightClusterOffsetY);

         joystickOffsetX = root.getFloat("joystickOffsetX", 0.0F);
         joystickOffsetY = root.getFloat("joystickOffsetY", 0.0F);
         joystickOffsetXIos = root.getFloat("joystickOffsetXIos", joystickOffsetX);
         joystickOffsetYIos = root.getFloat("joystickOffsetYIos", joystickOffsetY);

         chatNotifOffsetX = root.getFloat("chatNotifOffsetX", 0.0F);
         chatNotifOffsetY = root.getFloat("chatNotifOffsetY", 0.0F);
         chatNotifOffsetXIos = root.getFloat("chatNotifOffsetXIos", chatNotifOffsetX);
         chatNotifOffsetYIos = root.getFloat("chatNotifOffsetYIos", chatNotifOffsetY);

         fpsInfoOffsetX = root.getFloat("fpsInfoOffsetX", 0.0F);
         fpsInfoOffsetY = root.getFloat("fpsInfoOffsetY", 0.0F);
         fpsInfoOffsetXIos = root.getFloat("fpsInfoOffsetXIos", fpsInfoOffsetX);
         fpsInfoOffsetYIos = root.getFloat("fpsInfoOffsetYIos", fpsInfoOffsetY);

         float iconSz = root.getFloat("rechargeIconSize", 110.0F);
         if (iconSz >= 48.0F && iconSz <= 180.0F) {
            rechargeIconSize = iconSz;
         }
         float wpScale = root.getFloat("waypointButtonScale", 1.0F);
         if (wpScale >= 0.5F && wpScale <= 2.2F) {
            waypointButtonScale = wpScale;
         }
      } catch (Throwable t) {
         if (Gdx.app != null) {
            Gdx.app.error("HudLayoutConfig", "Failed to read config/hud_layout.json: " + t);
         }
      }
   }

   /** Applies latest offsets to the active GameHud immediately on the GL thread (no app restart needed). */
   public static void applyToLiveHud() {
      if (GameMain.instance != null && GameMain.instance.getLoginScreen() != null
            && GameMain.instance.getLoginScreen().debugScrollPane != null
            && GameMain.instance.getLoginScreen().debugScrollPane.POOL2 != null) {
         GameMain.instance.getLoginScreen().debugScrollPane.POOL2.applyLayout();
      }
   }
}
