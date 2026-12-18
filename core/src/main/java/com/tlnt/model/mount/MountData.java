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
   public long hp = 0L;
   public long mp = 0L;
   public long atk = 0L;
   public long atkMob = 0L;
   public long crit = 0L;
   public long critDmg = 0L;
   public long armor = 0L;
   public long armorPen = 0L;
   public long moveSpeed = 0L;

   /** Whether the Mount feature itself is unlocked via main quest progression (synced from server op 101 sub 0). */
   public boolean unlocked = false;
   /** Main quest ID that must be completed to unlock the Mount feature (default: NV 11). */
   public int unlockRequiredQuestId = MountCatalog.UNLOCK_REQUIRED_QUEST_ID;

   public boolean synced;
   public int version;

   public MountData() {
      this.unlockedSkins.add(1);
   }

   public boolean isFeatureUnlocked() {
      return this.synced && this.unlocked;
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
      this.hp = 0L;
      this.mp = 0L;
      this.atk = 0L;
      this.atkMob = 0L;
      this.crit = 0L;
      this.critDmg = 0L;
      this.armor = 0L;
      this.armorPen = 0L;
      this.moveSpeed = 0L;
      this.unlocked = false;
      this.unlockRequiredQuestId = MountCatalog.UNLOCK_REQUIRED_QUEST_ID;
      this.synced = false;
      this.version++;
   }
}
