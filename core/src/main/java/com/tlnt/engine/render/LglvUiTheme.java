package com.tlnt.engine.render;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps legacy 3-slice CompositeSprite triplets onto single-image LGLV NinePatch UI assets
 * under {@code ui/lglv/}, eliminating 3-slice stretching artifacts cleanly.
 */
public final class LglvUiTheme {

   public static final class NinePatchSpec {
      public final String path;
      public final int padX;
      public final int padY;

      public NinePatchSpec(String path, int padX, int padY) {
         this.path = path;
         this.padX = padX;
         this.padY = padY;
      }
   }

   private static final Map<String, NinePatchSpec> TRIPLET_MAP = new HashMap<>();

   static {
      // Primary Buttons & Action Bars
      TRIPLET_MAP.put("ui/10|ui/11|ui/12",    new NinePatchSpec("ui/lglv/btn_wood",      22, 16));
      TRIPLET_MAP.put("ui/51|ui/52|ui/53",    new NinePatchSpec("ui/lglv/btn_wood",      22, 16));
      TRIPLET_MAP.put("ui/54|ui/55|ui/56",    new NinePatchSpec("ui/lglv/btn_gold",      22, 16));
      TRIPLET_MAP.put("ui/57|ui/58|ui/59",    new NinePatchSpec("ui/lglv/btn_jade",      22, 16));
      TRIPLET_MAP.put("ui/124|ui/125|ui/126", new NinePatchSpec("ui/lglv/btn_wood",      20, 14));
      TRIPLET_MAP.put("ui/156|ui/157|ui/158", new NinePatchSpec("ui/lglv/btn_gold",      22, 16));

      // Input Fields & Login/Chat Boxes
      TRIPLET_MAP.put("ui/22|ui/23|ui/24",    new NinePatchSpec("ui/lglv/input_box",     18, 14));
      TRIPLET_MAP.put("ui/66|ui/67|ui/68",    new NinePatchSpec("ui/lglv/input_box",     18, 14));
      TRIPLET_MAP.put("ui/131|ui/132|ui/133", new NinePatchSpec("ui/lglv/input_box",     18, 14));
      TRIPLET_MAP.put("ui/151|ui/152|ui/153", new NinePatchSpec("ui/lglv/input_box",     18, 14));

      // Tabs & List Rows
      TRIPLET_MAP.put("ui/17|ui/18|ui/19",    new NinePatchSpec("ui/lglv/tab_jade",      18, 12));
      TRIPLET_MAP.put("ui/14|ui/15|ui/16",    new NinePatchSpec("ui/lglv/tab_dark",      18, 12));
      TRIPLET_MAP.put("ui/104|ui/105|ui/106", new NinePatchSpec("ui/lglv/row_panel",     16, 12));
      TRIPLET_MAP.put("ui/109|ui/110|ui/111", new NinePatchSpec("ui/lglv/tab_pill",      16, 12));

      // Entity Mini HP Bars
      TRIPLET_MAP.put("ui/178|ui/179|ui/180", new NinePatchSpec("ui/lglv/hp_mini_red",   10, 6));
      TRIPLET_MAP.put("ui/181|ui/182|ui/183", new NinePatchSpec("ui/lglv/hp_mini_jade",  10, 6));
   }

   private LglvUiTheme() {
   }

   public static NinePatchSpec lookup(String startPath, String middlePath, String endPath) {
      if (startPath == null || middlePath == null || endPath == null) {
         return null;
      }
      return TRIPLET_MAP.get(startPath + "|" + middlePath + "|" + endPath);
   }
}
