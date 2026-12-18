package com.tlnt.model.tower;

import com.badlogic.gdx.utils.Array;

/**
 * Client-side state for the 50-Floor Cultivation Tower ("Cổ Tháp Lạc Việt", Map #41, Opcode 102).
 */
public final class TowerData {

   public static final class RankEntry {
      public int rank;
      public int playerId;
      public String name;
      public int templateId;
      public int floor;
      public int timeSec;

      public RankEntry(int rank, int playerId, String name, int templateId, int floor, int timeSec) {
         this.rank = rank;
         this.playerId = playerId;
         this.name = name;
         this.templateId = templateId;
         this.floor = floor;
         this.timeSec = timeSec;
      }
   }

   public int highestFloor = 0;
   public int weeklyFloor = 0;
   public int weeklyTimeSec = 0;
   public int myRank = 0;
   public int claimedMilestone = 0;

   // Live run HUD state (when inside Map #41)
   public boolean inTower = false;
   public int activeFloor = 0;
   public int mobsRemaining = 0;
   public int totalMobs = 1;
   public boolean bossFloor = false;
   public String floorTitle = "";
   public int floorSecondsLeft = 0;
   public boolean floorCleared = false;
   public boolean isPartyRun = false;
   public long lastSyncMs = 0L;

   public final Array<RankEntry> weeklyRank = new Array<>();
   public int version = 0;

   public int nextMilestoneFloor() {
      int next = this.claimedMilestone + 5;
      return next <= 50 ? next : 0;
   }

   public boolean canClaimMilestone() {
      int next = nextMilestoneFloor();
      return next > 0 && this.highestFloor >= next;
   }

   public int liveSecondsLeft() {
      if (!this.inTower || this.floorSecondsLeft <= 0) {
         return 0;
      }
      long elapsed = (System.currentTimeMillis() - this.lastSyncMs) / 1000L;
      return Math.max(0, this.floorSecondsLeft - (int) elapsed);
   }
}
