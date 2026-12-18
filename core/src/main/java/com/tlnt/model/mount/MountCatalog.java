package com.tlnt.model.mount;

/**
 * Client-side catalog for the LGLV Mount / Spirit Beast ("Thú cưỡi / Linh thú") system.
 * IDs, names, costs and stat formulas match {@code com.tlnt.server.mount.MountCatalog}.
 */
public final class MountCatalog {

   public static final int MAX_LEVEL = 50;
   public static final int MAX_STAMINA = 100;
   public static final int MAX_GEAR_LEVEL = 20;
   public static final int MAX_SKILL_LEVEL = 10;
   public static final int GEAR_SLOTS = 4;
   public static final int SKILL_COUNT = 4;

   public static final byte MODE_REST = 0;
   public static final byte MODE_FOLLOW = 1;
   public static final byte MODE_RIDE = 2;

   /** Main quest that must be completed to unlock Mount (NV 11 "Đại Hội Lạc Việt" -> unlocks at NV 12). */
   public static final int UNLOCK_REQUIRED_QUEST_ID = 11;
   public static final int UNLOCK_AT_QUEST_ID = UNLOCK_REQUIRED_QUEST_ID + 1;
   public static final String UNLOCK_QUEST_NAME = "Đại Hội Lạc Việt";
   public static final String LOCKED_NOTICE =
         "Chưa mở khóa Thú cưỡi! Hãy hoàn thành Nhiệm vụ " + UNLOCK_REQUIRED_QUEST_ID
               + " \"" + UNLOCK_QUEST_NAME + "\" để mở khóa.";

   public static final long RESTORE_STAMINA_GOLD = 10_000L;

   public static final class SkinDef {
      public final int id;
      public final String name;
      public final String subtitle;
      public final String skeletonPath;
      public final String skinName;
      public final float uiScale;
      public final float worldScale;
      public final float seatOffsetX;
      public final float seatOffsetY;
      public final float mountOffsetY;
      public final boolean flying;
      public final long cost;
      public final boolean diamondCost;
      public final String bonusSummary;

      public SkinDef(
            int id, String name, String subtitle, String skeletonPath, String skinName,
            float uiScale, float worldScale, float seatOffsetX, float seatOffsetY, float mountOffsetY, boolean flying,
            long cost, boolean diamondCost, String bonusSummary) {
         this.id = id;
         this.name = name;
         this.subtitle = subtitle;
         this.skeletonPath = skeletonPath;
         this.skinName = skinName;
         this.uiScale = uiScale;
         this.worldScale = worldScale;
         this.seatOffsetX = seatOffsetX;
         this.seatOffsetY = seatOffsetY;
         this.mountOffsetY = mountOffsetY;
         this.flying = flying;
         this.cost = cost;
         this.diamondCost = diamondCost;
         this.bonusSummary = bonusSummary;
      }
   }

   public static final class GearDef {
      public final int slot;
      public final String name;
      public final String shortName;
      public final String iconPath;
      public final String perLevelBonus;

      public GearDef(int slot, String name, String shortName, String iconPath, String perLevelBonus) {
         this.slot = slot;
         this.name = name;
         this.shortName = shortName;
         this.iconPath = iconPath;
         this.perLevelBonus = perLevelBonus;
      }
   }

   public static final class SkillDef {
      public final int index;
      public final String name;
      public final int requiredMountLevel;
      public final String iconPath;
      public final String description;

      public SkillDef(int index, String name, int requiredMountLevel, String iconPath, String description) {
         this.index = index;
         this.name = name;
         this.requiredMountLevel = requiredMountLevel;
         this.iconPath = iconPath;
         this.description = description;
      }
   }

   public static final SkinDef[] SKINS = {
      new SkinDef(1, "Bạch Hổ Tuyết Lĩnh", "Linh Thú Lạc Việt",
            "skeletons/mobs/Leopard", "lv2", 225.0F, 0.44F, -0.26F, 0.50F, 0.0F, false,
            0L, false, "+120 HP, +40 Tấn công, +95 Tốc chạy"),
      new SkinDef(2, "Lộc Thần Đại Ngàn", "Linh Thú Thảo Nguyên",
            "skeletons/mobs/Deer", "lv1", 132.0F, 0.28F, -0.24F, 0.54F, 0.0F, false,
            150_000L, false, "+220 HP, +65 Tấn công, +22 Giáp, +115 Tốc chạy"),
      new SkinDef(3, "Sói Tuyết Băng Lĩnh", "Linh Thú Băng Nguyên",
            "skeletons/mobs/Wolf", "lv2", 215.0F, 0.42F, -0.22F, 0.51F, 0.0F, false,
            350_000L, false, "+320 HP, +95 Tấn công, +45 Chí mạng, +130 Tốc chạy"),
      new SkinDef(4, "Linh Ngưu Thượng Ngàn", "Thần Thú Sơn Cước",
            "skeletons/mobs/Yak", "lv2", 205.0F, 0.42F, -0.32F, 0.80F, 0.0F, false,
            650_000L, false, "+520 HP, +120 Tấn công, +55 Giáp, +120 Tốc chạy"),
      new SkinDef(5, "Kim Sư Lạc Việt", "Hoàng Kim Chiến Thú",
            "skeletons/mobs/Lion", "lv3", 195.0F, 0.39F, -0.34F, 0.47F, 0.0F, false,
            1_200_000L, false, "+680 HP, +170 Tấn công, +65 Chí mạng, +150 Tốc chạy"),
      new SkinDef(6, "Huyền Lang Trăng Máu", "Nguyệt Ảnh Ma Lang",
            "skeletons/mobs/Moon_Wolf", "lv3", 148.0F, 0.31F, -0.34F, 0.52F, 0.0F, false,
            2_500_000L, false, "+850 HP, +230 Tấn công, +95 CM, +12% STCM, +165 Tốc"),
      new SkinDef(7, "Cổ Tượng Ngàn Năm", "Thánh Thú Hùng Vương",
            "skeletons/mobs/Mammoth", "lv3", 210.0F, 0.48F, -0.26F, 1.04F, 0.0F, false,
            120L, true, "+1.400 HP, +260 Tấn công, +110 Giáp, +145 Tốc chạy"),
      new SkinDef(8, "Phượng Hoàng Lạc Việt", "Thần Điểu Chí Tôn",
            "skeletons/mobs/Hawk", "lv3", 118.0F, 0.25F, -0.06F, 0.44F, 0.28F, true,
            300L, true, "+1.800 HP, +380 Tấn công, +140 CM, +20% STCM, +195 Tốc")
   };

   public static final GearDef[] GEARS = {
      new GearDef(0, "Yên Cưỡi Linh Thú", "Yên cưỡi", "icon/990", "+90 HP, +35 MP, +6 Tốc chạy / cấp"),
      new GearDef(1, "Cổ Giáp Linh Thú", "Cổ giáp", "icon/991", "+22 Giáp, +14 Xuyên giáp, +45 HP / cấp"),
      new GearDef(2, "Nhẫn Linh Thú", "Nhẫn linh", "icon/992", "+32 Tấn công, +25 Chí mạng, +2% STCM / cấp"),
      new GearDef(3, "Chiến Hài Linh Thú", "Chiến hài", "icon/993", "+26 TC quái, +18 Giáp, +8 Tốc chạy / cấp")
   };

   public static final SkillDef[] SKILLS = {
      new SkillDef(0, "Tốc Hành Lạc Việt", 1, "icon/990", "Mỗi cấp tăng +12 Tốc độ di chuyển & +30 Né tránh."),
      new SkillDef(1, "Linh Giáp Hộ Thân", 3, "icon/991", "Mỗi cấp tăng +150 HP tối đa & +28 Giáp."),
      new SkillDef(2, "Bá Khí Săn Mồi", 5, "icon/993", "Mỗi cấp tăng +42 Tấn công lên quái & +24 Xuyên giáp."),
      new SkillDef(3, "Cuồng Nộ Linh Thú", 8, "icon/992", "Mỗi cấp tăng +48 Tấn công, +35 Chí mạng & +3% ST Chí mạng.")
   };

   public static SkinDef skin(int id) {
      for (int i = 0; i < SKINS.length; i++) {
         if (SKINS[i].id == id) {
            return SKINS[i];
         }
      }
      return SKINS[0];
   }

   public static long feedCostGold(int level) {
      int lv = Math.max(1, level);
      return 5_000L + (lv - 1L) * 3_500L;
   }

   public static long gearUpgradeCostGold(int currentGearLevel) {
      int lv = Math.max(0, currentGearLevel);
      return 10_000L + 15_000L * (lv + 1L) * (lv + 1L) / 2L;
   }

   public static long skillUpgradeCostGold(int currentSkillLevel) {
      int lv = Math.max(0, currentSkillLevel);
      return 25_000L * (lv + 1L) + 15_000L * lv * lv;
   }

   private MountCatalog() {
   }
}
