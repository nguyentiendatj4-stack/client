package com.tlnt.model.mount;

import com.badlogic.gdx.utils.IntSet;

/**
 * Local player's Mount state synchronized from the server via opcode 101 sub 0.
 */
public final class MountData {
   public int level = 1;
   public long exp = 0L;
   public long maxExp = 500L;
   public int stamina = MountCatalog.MAX_STAMINA;
   public int maxStamina = MountCatalog.MAX_STAMINA;
   public byte mode = MountCatalog.MODE_REST;
   public int activeSkinId = 1;
   public final int[] gearLevels = new int[MountCatalog.GEAR_SLOTS];
   public final int[] skillLevels = new int[MountCatalog.SKILL_COUNT];
   public final IntSet unlockedSkins = new IntSet();

   // Server-computed mount stats displayed in the "Thuộc tính" sub-tab
   public long hp = 365L;
   public long mp = 240L;
   public long atk = 107L;
   public long atkMob = 76L;
   public long crit = 38L;
   public long critDmg = 6L;
   public long armor = 29L;
   public long armorPen = 26L;
   public long moveSpeed = 95L;

   public boolean synced;
   public int version;

   public MountData() {
      this.unlockedSkins.add(1);
   }

   public boolean isUnlocked(int skinId) {
      return skinId == 1 || this.unlockedSkins.contains(skinId);
   }

   public void reset() {
      this.level = 1;
      this.exp = 0L;
      this.maxExp = 500L;
      this.stamina = MountCatalog.MAX_STAMINA;
      this.maxStamina = MountCatalog.MAX_STAMINA;
      this.mode = MountCatalog.MODE_REST;
      this.activeSkinId = 1;
      for (int i = 0; i < this.gearLevels.length; i++) {
         this.gearLevels[i] = 0;
      }
      for (int i = 0; i < this.skillLevels.length; i++) {
         this.skillLevels[i] = 0;
      }
      this.unlockedSkins.clear();
      this.unlockedSkins.add(1);
      this.synced = false;
      this.version++;
   }
}
