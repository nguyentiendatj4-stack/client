package com.tlnt.engine.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.tlnt.util.FileStorage;
import java.util.HashMap;
import java.util.Map;

/**
 * Semantic asset path resolver for Linh Giới Lạc Việt (LGLV).
 *
 * <p>Cleanly separates world maps, NPC portraits, rarity slot frames, UI NinePatch kits,
 * and standard square icons into dedicated folders instead of mixing everything into legacy {@code icon/}.</p>
 */
public final class LglvAssetPaths {
   private static final Map<String, String> LEGACY_TO_LGLV = new HashMap<>();
   private static TextureRegion transparent1x1;

   static {
      // World map
      LEGACY_TO_LGLV.put("icon/465", "maps/world_map");

      // 20 NPC dialog portraits -> portraits/npcs/npc_<skelId>
      LEGACY_TO_LGLV.put("icon/547", "portraits/npcs/npc_18");
      LEGACY_TO_LGLV.put("icon/548", "portraits/npcs/npc_17");
      LEGACY_TO_LGLV.put("icon/549", "portraits/npcs/npc_16");
      LEGACY_TO_LGLV.put("icon/550", "portraits/npcs/npc_15");
      LEGACY_TO_LGLV.put("icon/551", "portraits/npcs/npc_14");
      LEGACY_TO_LGLV.put("icon/552", "portraits/npcs/npc_13");
      LEGACY_TO_LGLV.put("icon/553", "portraits/npcs/npc_12");
      LEGACY_TO_LGLV.put("icon/554", "portraits/npcs/npc_6");
      LEGACY_TO_LGLV.put("icon/555", "portraits/npcs/npc_10");
      LEGACY_TO_LGLV.put("icon/556", "portraits/npcs/npc_9");
      LEGACY_TO_LGLV.put("icon/557", "portraits/npcs/npc_8");
      LEGACY_TO_LGLV.put("icon/558", "portraits/npcs/npc_7");
      LEGACY_TO_LGLV.put("icon/559", "portraits/npcs/npc_11");
      LEGACY_TO_LGLV.put("icon/560", "portraits/npcs/npc_5");
      LEGACY_TO_LGLV.put("icon/561", "portraits/npcs/npc_4");
      LEGACY_TO_LGLV.put("icon/562", "portraits/npcs/npc_3");
      LEGACY_TO_LGLV.put("icon/563", "portraits/npcs/npc_2");
      LEGACY_TO_LGLV.put("icon/564", "portraits/npcs/npc_1");
      LEGACY_TO_LGLV.put("icon/741", "portraits/npcs/npc_20");
      LEGACY_TO_LGLV.put("icon/969", "portraits/npcs/npc_21");

      // Animated rarity item slot frames (icon/500..515 Nhật ấn, icon/526..541 Nguyệt ấn) -> frames/rarity/frame_<id>
      // Keep icon/516..525 as Nguyệt ấn star badges (SPECIAL_ICON_FRAMES, 46x26) — do NOT remap them to frames!
      for (int id = 500; id <= 515; id++) {
         LEGACY_TO_LGLV.put("icon/" + id, "frames/rarity/frame_" + id);
      }
      for (int id = 526; id <= 541; id++) {
         LEGACY_TO_LGLV.put("icon/" + id, "frames/rarity/frame_" + id);
      }
   }

   private LglvAssetPaths() {
   }

   public static boolean isTransparentPlaceholder(String normalizedPath) {
      return "icon/0".equals(normalizedPath) || "icon/0.png".equals(normalizedPath);
   }

   public static TextureRegion getTransparent1x1() {
      if (transparent1x1 == null) {
         Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
         pm.setColor(0f, 0f, 0f, 0f);
         pm.fill();
         Texture tex = new Texture(pm);
         pm.dispose();
         transparent1x1 = new TextureRegion(tex);
      }
      return transparent1x1;
   }

   /**
    * Resolves a normalized asset path (without leading slash, forward slashes) to its semantic LGLV file
    * if that file exists on external DataGame storage; otherwise returns the original path.
    */
   public static String resolvePreferredPng(String normalizedWithoutExt) {
      String mapped = LEGACY_TO_LGLV.get(normalizedWithoutExt);
      if (mapped != null) {
         String candidate = mapped + ".png";
         if (FileStorage.getExternalFile(candidate).exists()) {
            return candidate;
         }
      }
      return normalizedWithoutExt + ".png";
   }
}
