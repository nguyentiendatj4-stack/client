package com.tlnt.ui.window.mount;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.tlnt.core.GameState;
import com.tlnt.core.audio.AudioManager;
import com.tlnt.core.audio.FontManager;
import com.tlnt.engine.render.Anchor;
import com.tlnt.engine.render.CompositeSprite;
import com.tlnt.engine.render.NinePatchAsset;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.render.TextureAsset;
import com.tlnt.model.mount.MountCatalog;
import com.tlnt.model.mount.MountData;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.widget.ScrollPaneFactory;
import com.tlnt.ui.widget.ShapeButton;
import com.tlnt.ui.window.GamePanel;
import com.tlnt.ui.window.charinfo.CharacterModelActor;
import com.tlnt.util.GameUtils;

/**
 * 4th tab inside {@link com.tlnt.ui.window.character.CharacterWindow}: "Thú cưỡi" (Mount / Spirit Beast).
 * Styled 100% in original LGLV Warm Parchment / Gilded Bronze / Spirit Jade aesthetics.
 *
 * Layout inside 1247 x 610 contentGroup:
 * - Left Panel  (500 x 610 at x=0): Mount header, Level/EXP bar, Stamina bar, live Spine preview + quick Ride button,
 *   selected gear upgrade bar, and 4 interactive Mount Equipment Slots (icon/990..993).
 * - Right Panel (727 x 610 at x=520): 4 sub-tabs ("Thuộc tính", "Kỹ năng", "Trạng thái", "Ngoại trang")
 *   with full server-backed actions.
 */
public final class MountTab extends GamePanel {

   private static final float LEFT_W = 500.0F;
   private static final float RIGHT_X = 520.0F;
   private static final float RIGHT_W = 727.0F;
   private static final float PANEL_H = 610.0F;

   private static final String INK_TITLE = "#5B3214";
   private static final String INK_BODY = "#73421E";
   private static final String INK_VALUE = "#46250E";
   private static final String INK_MUTED = "#876342";

   private static final Color SUBTAB_ACTIVE_FILL = new Color(0.95F, 0.77F, 0.22F, 1.0F);
   private static final Color SUBTAB_IDLE_FILL = new Color(0.95F, 0.89F, 0.74F, 1.0F);
   private static final Color SUBTAB_BORDER = new Color(0.55F, 0.34F, 0.16F, 0.85F);
   private static final Color SUBTAB_ACTIVE_TEXT = new Color(0.32F, 0.16F, 0.05F, 1.0F);
   private static final Color SUBTAB_IDLE_TEXT = new Color(0.49F, 0.29F, 0.13F, 1.0F);

   private static final Color PILL_BG = new Color(0.47F, 0.31F, 0.17F, 0.86F);
   private static final Color PILL_BORDER = new Color(0.84F, 0.65F, 0.32F, 0.90F);
   private static final Color CARD_BG = new Color(0.96F, 0.91F, 0.79F, 0.92F);
   private static final Color CARD_SELECTED_BG = new Color(0.99F, 0.93F, 0.74F, 0.98F);
   private static final Color CARD_BORDER = new Color(0.67F, 0.47F, 0.26F, 0.68F);
   private static final Color CARD_SELECTED_BORDER = new Color(0.86F, 0.60F, 0.14F, 1.0F);
   private static final Color STAMINA_FILL = new Color(0.18F, 0.72F, 0.92F, 1.0F);
   private static final Color STAMINA_HIGHLIGHT = new Color(0.54F, 0.89F, 0.99F, 0.85F);
   private static final Color EXP_BAR_TEXT = new Color(1.0F, 1.0F, 1.0F, 0.96F);
   private static final Color EMERALD = new Color(0.13F, 0.56F, 0.25F, 1.0F);
   private static final Color GOLD_BADGE = new Color(1.0F, 0.90F, 0.35F, 1.0F);
   private static final Color DISABLED_TINT = new Color(0.70F, 0.68F, 0.64F, 1.0F);
   private static final Color COST_YELLOW = new Color(1.0F, 0.92F, 0.58F, 1.0F);
   private static final Color DIVIDER = new Color(0.62F, 0.43F, 0.23F, 0.28F);
   private static final Color LOCK_BANNER_BG = new Color(0.28F, 0.16F, 0.08F, 0.94F);
   private static final Color LOCK_NOTICE_BG = new Color(0.93F, 0.85F, 0.72F, 0.92F);
   private static final Color SUBTAB_LOCKED_FILL = new Color(0.84F, 0.80F, 0.73F, 0.88F);
   private static final Color SUBTAB_LOCKED_TEXT = new Color(0.50F, 0.44F, 0.37F, 0.90F);

   private final NinePatchAsset panelBg;
   private final NinePatchAsset slotNormalBg;
   private final NinePatchAsset slotSelectedBg;
   private final TextureAsset barTrackTex;
   private final TextureAsset expFillTex;
   private final TextureAsset stageFrameTex;

   private final CharacterModelActor previewActor;
   private final MountGearSlot[] gearSlots = new MountGearSlot[MountCatalog.GEAR_SLOTS];
   private final ActionPillButton quickRideBtn;
   private final ActionPillButton previewAnimBtn;
   private final ActionPillButton gearUpgradeBtn;

   private final SubTabButton[] subTabButtons = new SubTabButton[4];
   private final Table rightListTable;
   private final ScrollPane rightScroll;
   private final ActionPillButton trainFeedBtn;

   private int activeSubTab = 0;
   private int selectedGearSlot = 0;
   private int previewSkinId = -1;
   private int loadedPreviewSkinId = -1;
   private boolean previewRunning = false;
   private int lastSyncedVersion = -1;
   private int lastQuestId = -1;

   public MountTab(RenderContext ctx) {
      super(ctx);
      this.setSize(1247.0F, PANEL_H);
      this.panelBg = NinePatchAsset.obtain("ui/100", 50);
      this.slotNormalBg = NinePatchAsset.obtain("ui/99", 20);
      this.slotSelectedBg = NinePatchAsset.obtain("ui/103", 50);
      this.barTrackTex = TextureAsset.obtain("ui/87");
      this.expFillTex = TextureAsset.obtain("ui/88");
      this.stageFrameTex = TextureAsset.obtain("ui/101");

      // Live Spine mount preview on left panel
      this.previewActor = new CharacterModelActor(ctx);
      this.previewActor.setSize(280.0F, 210.0F);
      this.previewActor.setPosition(LEFT_W / 2.0F - 140.0F, 206.0F);
      this.previewActor.setTouchable(Touchable.disabled);
      this.addActor(this.previewActor);

      // Quick Ride / Dismount button in top-right of preview stage (with generous inner margin)
      this.quickRideBtn = new ActionPillButton(ctx, "Cưỡi thú", "Phím M", () -> {
         MountData md = GameState.mountData;
         if (!md.isFeatureUnlocked()) {
            return;
         }
         byte nextMode = md.mode == MountCatalog.MODE_RIDE ? MountCatalog.MODE_REST : MountCatalog.MODE_RIDE;
         ServerPacketSender.getInstance().sendMountSetMode(nextMode);
      });
      this.quickRideBtn.setBounds(LEFT_W - 154.0F, 382.0F, 122.0F, 48.0F);
      this.addActor(this.quickRideBtn);

      // Preview Motion toggle in top-left of preview stage (Idle vs Gallop/Fly)
      this.previewAnimBtn = new ActionPillButton(ctx, "Chạy thử", "Động tác", () -> {
         if (!GameState.mountData.isFeatureUnlocked()) {
            return;
         }
         this.previewRunning = !this.previewRunning;
         this.applyPreviewAnimation();
      });
      this.previewAnimBtn.setBounds(32.0F, 382.0F, 114.0F, 48.0F);
      this.addActor(this.previewAnimBtn);

      // Selected gear upgrade action button (sits cleanly above the 4 gear slots)
      this.gearUpgradeBtn = new ActionPillButton(ctx, "Cường hóa", "17.500 Vàng", () -> {
         if (!GameState.mountData.isFeatureUnlocked()) {
            return;
         }
         ServerPacketSender.getInstance().sendMountUpgradeGear(this.selectedGearSlot);
      });
      this.gearUpgradeBtn.setBounds(LEFT_W - 160.0F, 128.0F, 140.0F, 48.0F);
      this.addActor(this.gearUpgradeBtn);

      // 4 Mount Equipment Slots along the bottom of the left panel
      float slotSize = 100.0F;
      float slotGap = 14.0F;
      float startX = (LEFT_W - (4.0F * slotSize + 3.0F * slotGap)) / 2.0F;
      for (int i = 0; i < MountCatalog.GEAR_SLOTS; i++) {
         final int slotIdx = i;
         MountGearSlot slotBtn = new MountGearSlot(ctx, slotIdx);
         slotBtn.setBounds(startX + i * (slotSize + slotGap), 16.0F, slotSize, slotSize);
         slotBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               if (!GameState.mountData.isFeatureUnlocked()) {
                  return;
               }
               AudioManager.playSound("click", null);
               MountTab.this.selectedGearSlot = slotIdx;
               MountTab.this.updateLeftActionButtons();
            }
         });
         this.gearSlots[i] = slotBtn;
         this.addActor(slotBtn);
      }

      // Right Panel: 4 Sub-Tab buttons across top
      String[] tabTitles = {"Thuộc tính", "Kỹ năng", "Trạng thái", "Ngoại trang"};
      float tabW = 162.0F;
      float tabGap = 12.0F;
      float tabStartX = RIGHT_X + (RIGHT_W - (4.0F * tabW + 3.0F * tabGap)) / 2.0F;
      for (int i = 0; i < 4; i++) {
         final int tabIdx = i;
         SubTabButton btn = new SubTabButton(ctx, tabTitles[i], tabIdx);
         btn.setBounds(tabStartX + i * (tabW + tabGap), PANEL_H - 66.0F, tabW, 46.0F);
         btn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               if (!GameState.mountData.isFeatureUnlocked()) {
                  return;
               }
               AudioManager.playSound("click", null);
               if (MountTab.this.activeSubTab != tabIdx) {
                  MountTab.this.activeSubTab = tabIdx;
                  if (tabIdx != 3) {
                     MountTab.this.previewSkinId = -1;
                     MountTab.this.syncPreviewSkeleton();
                  }
                  MountTab.this.rebuildRightContent();
               }
            }
         });
         this.subTabButtons[i] = btn;
         this.addActor(btn);
      }

      // Scrollable content area on right panel
      this.rightListTable = new Table().top().left();
      this.rightScroll = ScrollPaneFactory.createScrollPane(this.rightListTable);
      this.rightScroll.setBounds(RIGHT_X + 18.0F, 92.0F, RIGHT_W - 36.0F, PANEL_H - 170.0F);
      this.addActor(this.rightScroll);

      // Footer train/feed EXP button (shown on "Thuộc tính" sub-tab)
      this.trainFeedBtn = new ActionPillButton(ctx, "Luyện cấp Linh thú", "5.000 Vàng", () -> {
         if (!GameState.mountData.isFeatureUnlocked()) {
            return;
         }
         ServerPacketSender.getInstance().sendMountFeed();
      });
      this.trainFeedBtn.setBounds(RIGHT_X + RIGHT_W / 2.0F - 140.0F, 22.0F, 280.0F, 54.0F);
      this.addActor(this.trainFeedBtn);

      this.syncPreviewSkeleton();
      this.rebuildRightContent();
      this.updateLeftActionButtons();
   }

   @Override
   public void onShow() {
      this.previewSkinId = -1;
      ServerPacketSender.getInstance().sendMountRequestState();
      this.refresh();
   }

   @Override
   public void refresh() {
      this.lastSyncedVersion = GameState.mountData.version;
      this.lastQuestId = GameState.tutorialState != null ? GameState.tutorialState.questId : 0;
      if (!GameState.mountData.isFeatureUnlocked()) {
         this.previewSkinId = -1;
         this.previewRunning = false;
      }
      this.syncPreviewSkeleton();
      this.updateLeftActionButtons();
      this.rebuildRightContent();
   }

   @Override
   public void onUpdate(float delta) {
      int curQuest = GameState.tutorialState != null ? GameState.tutorialState.questId : 0;
      if (this.lastSyncedVersion != GameState.mountData.version || this.lastQuestId != curQuest) {
         this.refresh();
      }
   }

   private int displayedSkinId() {
      if (!GameState.mountData.isFeatureUnlocked()) {
         return 1;
      }
      return this.previewSkinId > 0 ? this.previewSkinId : GameState.mountData.activeSkinId;
   }

   private void syncPreviewSkeleton() {
      boolean unlocked = GameState.mountData.isFeatureUnlocked();
      int skinId = this.displayedSkinId();
      MountCatalog.SkinDef def = MountCatalog.skin(skinId);
      this.previewActor.skeletonScale.set(def.uiScale, def.uiScale);
      if (unlocked) {
         this.previewActor.setColor(Color.WHITE);
      } else {
         this.previewActor.setColor(0.32F, 0.28F, 0.25F, 0.90F);
      }
      if (this.loadedPreviewSkinId != skinId) {
         this.loadedPreviewSkinId = skinId;
         this.previewActor.pendingLoadState.clear();
         this.previewActor.skeletonHashCode = 0;
         this.previewActor.loadSkeleton(def.skeletonPath, def.skinName);
         this.applyPreviewAnimation();
      } else if (!unlocked && this.previewRunning) {
         this.previewRunning = false;
         this.applyPreviewAnimation();
      }
   }

   private void applyPreviewAnimation() {
      boolean unlocked = GameState.mountData.isFeatureUnlocked();
      MountCatalog.SkinDef def = MountCatalog.skin(this.displayedSkinId());
      boolean run = unlocked && this.previewRunning;
      String anim = run ? (def.flying ? "fly" : "run") : "idle";
      this.previewActor.playAnimation(anim, true, run ? 1.08F : 1.0F);
      if (this.previewAnimBtn != null) {
         if (!unlocked) {
            this.previewAnimBtn.setLabels("Đã khóa", "Linh thú");
            this.previewAnimBtn.setDisabled(true);
         } else {
            this.previewAnimBtn.setLabels(run ? "Đứng yên" : (def.flying ? "Bay thử" : "Chạy thử"), "Động tác");
            this.previewAnimBtn.setDisabled(false);
         }
      }
   }

   private void updateLeftActionButtons() {
      MountData md = GameState.mountData;
      boolean unlocked = md.isFeatureUnlocked();
      int reqQuest = md.unlockRequiredQuestId > 0 ? md.unlockRequiredQuestId : MountCatalog.UNLOCK_REQUIRED_QUEST_ID;

      for (int i = 0; i < this.gearSlots.length; i++) {
         this.gearSlots[i].setDisabled(!unlocked);
      }
      for (int i = 0; i < this.subTabButtons.length; i++) {
         this.subTabButtons[i].setDisabled(!unlocked);
      }

      if (!unlocked) {
         this.quickRideBtn.setLabels("Đã khóa", "Xong NV " + reqQuest);
         this.quickRideBtn.setDisabled(true);
         this.previewAnimBtn.setLabels("Đã khóa", "Linh thú");
         this.previewAnimBtn.setDisabled(true);
         this.gearUpgradeBtn.setLabels("Đã khóa", "Xong NV " + reqQuest);
         this.gearUpgradeBtn.setDisabled(true);
         this.trainFeedBtn.setLabels("Đã khóa", "Xong NV " + reqQuest);
         this.trainFeedBtn.setDisabled(true);
         return;
      }

      this.applyPreviewAnimation();
      if (md.mode == MountCatalog.MODE_RIDE) {
         this.quickRideBtn.setLabels("Xuống thú", "Phím M");
         this.quickRideBtn.setDisabled(false);
      } else {
         this.quickRideBtn.setLabels("Cưỡi thú", "Phím M");
         this.quickRideBtn.setDisabled(md.stamina <= 0);
      }

      int curGearLv = md.gearLevels[this.selectedGearSlot];
      if (curGearLv >= MountCatalog.MAX_GEAR_LEVEL) {
         this.gearUpgradeBtn.setLabels("Tối đa", "+" + MountCatalog.MAX_GEAR_LEVEL);
         this.gearUpgradeBtn.setDisabled(true);
      } else {
         long cost = MountCatalog.gearUpgradeCostGold(curGearLv);
         this.gearUpgradeBtn.setLabels("Cường hóa", formatNum(cost) + " Vàng");
         this.gearUpgradeBtn.setDisabled(false);
      }

      if (md.level >= MountCatalog.MAX_LEVEL) {
         this.trainFeedBtn.setLabels("Đạt cấp tối đa", "Cấp " + MountCatalog.MAX_LEVEL);
         this.trainFeedBtn.setDisabled(true);
      } else {
         long feedCost = MountCatalog.feedCostGold(md.level);
         this.trainFeedBtn.setLabels("Luyện cấp (+EXP)", formatNum(feedCost) + " Vàng");
         this.trainFeedBtn.setDisabled(false);
      }
   }

   private void rebuildRightContent() {
      this.rightListTable.clear();
      MountData md = GameState.mountData;
      float rowW = RIGHT_W - 44.0F;

      if (!md.isFeatureUnlocked()) {
         this.trainFeedBtn.setVisible(false);
         this.rightScroll.setBounds(RIGHT_X + 18.0F, 20.0F, RIGHT_W - 36.0F, PANEL_H - 98.0F);
         MountLockedPanel lockedPanel = new MountLockedPanel(super.renderContext, md);
         this.rightListTable.add(lockedPanel).size(rowW, 498.0F).row();
         return;
      }

      boolean showFooter = this.activeSubTab == 0;
      this.trainFeedBtn.setVisible(showFooter);
      if (showFooter) {
         this.rightScroll.setBounds(RIGHT_X + 18.0F, 88.0F, RIGHT_W - 36.0F, PANEL_H - 166.0F);
      } else {
         this.rightScroll.setBounds(RIGHT_X + 18.0F, 20.0F, RIGHT_W - 36.0F, PANEL_H - 98.0F);
      }

      MountCatalog.SkinDef activeSkin = MountCatalog.skin(md.activeSkinId);

      if (this.activeSubTab == 0) {
         // Sub-tab 0: Thuộc tính
         String modeText = modeLabel(md.mode);
         addStatRow(rowW, "Linh thú", activeSkin.name, false);
         addStatRow(rowW, "Phẩm chất", activeSkin.subtitle, false);
         addStatRow(rowW, "Cấp độ", md.level + " / " + MountCatalog.MAX_LEVEL, false);
         addStatRow(rowW, "Trạng thái", modeText + (md.mode == MountCatalog.MODE_REST ? " (50% chỉ số)" : " (100% chỉ số)"), md.mode == MountCatalog.MODE_RIDE);
         addStatRow(rowW, "Tốc độ cưỡi", "+" + formatNum(md.moveSpeed) + (md.mode == MountCatalog.MODE_RIDE ? " (Đang kích hoạt)" : " (Khi cưỡi)"), md.mode == MountCatalog.MODE_RIDE);
         addStatRow(rowW, "HP cộng thêm", "+" + formatNum(md.hp), false);
         addStatRow(rowW, "MP cộng thêm", "+" + formatNum(md.mp), false);
         addStatRow(rowW, "Tấn công", "+" + formatNum(md.atk), false);
         addStatRow(rowW, "Tấn công lên quái", "+" + formatNum(md.atkMob), false);
         addStatRow(rowW, "Chí mạng", "+" + formatNum(md.crit), false);
         addStatRow(rowW, "Sát thương chí mạng", "+" + md.critDmg + "%", false);
         addStatRow(rowW, "Giáp", "+" + formatNum(md.armor), false);
         addStatRow(rowW, "Xuyên giáp", "+" + formatNum(md.armorPen), false);
      } else if (this.activeSubTab == 1) {
         // Sub-tab 1: Kỹ năng
         for (int i = 0; i < MountCatalog.SKILLS.length; i++) {
            SkillCard card = new SkillCard(super.renderContext, MountCatalog.SKILLS[i], md);
            this.rightListTable.add(card).size(rowW, 114.0F).padBottom(10.0F).row();
         }
      } else if (this.activeSubTab == 2) {
         // Sub-tab 2: Trạng thái
         ModeCard rideCard = new ModeCard(super.renderContext, MountCatalog.MODE_RIDE,
               "Cưỡi thú",
               "Ngồi trên lưng linh thú, kích hoạt 100% chỉ số chiến đấu và cộng +" + formatNum(md.moveSpeed) + " tốc độ chạy!",
               md.mode == MountCatalog.MODE_RIDE,
               md.stamina <= 0 && md.mode != MountCatalog.MODE_RIDE);
         this.rightListTable.add(rideCard).size(rowW, 112.0F).padBottom(10.0F).row();

         ModeCard followCard = new ModeCard(super.renderContext, MountCatalog.MODE_FOLLOW,
               "Đi theo",
               "Linh thú đồng hành phía sau nhân vật, kích hoạt 100% chỉ số chiến đấu.",
               md.mode == MountCatalog.MODE_FOLLOW,
               false);
         this.rightListTable.add(followCard).size(rowW, 112.0F).padBottom(10.0F).row();

         ModeCard restCard = new ModeCard(super.renderContext, MountCatalog.MODE_REST,
               "Thu hồi",
               "Thu hồi linh thú nghỉ ngơi (vẫn giữ 50% chỉ số liên kết bị động).",
               md.mode == MountCatalog.MODE_REST,
               false);
         this.rightListTable.add(restCard).size(rowW, 112.0F).padBottom(14.0F).row();

         StaminaCard staminaCard = new StaminaCard(super.renderContext, md);
         this.rightListTable.add(staminaCard).size(rowW, 102.0F).padBottom(8.0F).row();
      } else {
         // Sub-tab 3: Ngoại trang (8 original LGLV mounts)
         for (int i = 0; i < MountCatalog.SKINS.length; i++) {
            SkinCard card = new SkinCard(super.renderContext, MountCatalog.SKINS[i], md);
            this.rightListTable.add(card).size(rowW, 104.0F).padBottom(10.0F).row();
         }
      }
   }

   private void addStatRow(float width, String label, String value, boolean highlightGreen) {
      StatLineActor row = new StatLineActor(super.renderContext, label, value, highlightGreen);
      this.rightListTable.add(row).size(width, 35.0F).row();
   }

   @Override
   public void draw(Batch batch, float parentAlpha) {
      float x = this.getX();
      float y = this.getY();

      // 1. Left & Right Parchment NinePatch Cards
      super.renderContext.drawNinePatch(this.panelBg, x, y, LEFT_W, PANEL_H, Anchor.BOTTOM_LEFT);
      super.renderContext.drawNinePatch(this.panelBg, x + RIGHT_X, y, RIGHT_W, PANEL_H, Anchor.BOTTOM_LEFT);

      MountData md = GameState.mountData;
      boolean unlocked = md.isFeatureUnlocked();
      int reqQuest = md.unlockRequiredQuestId > 0 ? md.unlockRequiredQuestId : MountCatalog.UNLOCK_REQUIRED_QUEST_ID;
      MountCatalog.SkinDef shownSkin = MountCatalog.skin(this.displayedSkinId());

      // 2. Left Header: Title + Subtitle Pill
      super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "Thú cưỡi",
            x + LEFT_W / 2.0F, y + 576.0F, Anchor.CENTER, 28.0F, INK_TITLE);

      float pillW = 390.0F;
      float pillH = 34.0F;
      float pillX = x + (LEFT_W - pillW) / 2.0F;
      float pillY = y + 522.0F;
      super.renderContext.getShapeDrawer().drawFilledRectangle(pillX, pillY, pillW, pillH, unlocked ? PILL_BG : LOCK_BANNER_BG);
      super.renderContext.getShapeDrawer().drawRectangle(pillX, pillY, pillW, pillH, PILL_BORDER, 2.0F);
      String subtitleStr;
      if (!unlocked) {
         subtitleStr = "[Chưa mở khóa] " + shownSkin.name;
      } else if (this.previewSkinId > 0 && this.previewSkinId != md.activeSkinId) {
         subtitleStr = "[Xem thử] " + shownSkin.name;
      } else {
         subtitleStr = shownSkin.name + " • " + shownSkin.subtitle;
      }
      super.renderContext.drawText(FontManager.PLAIN_FONT, subtitleStr,
            x + LEFT_W / 2.0F, pillY + pillH / 2.0F, Anchor.CENTER, 16.5F, unlocked ? Color.WHITE : GOLD_BADGE);

      // 3. Level + EXP Progress Bar
      float barX = x + 132.0F;
      float barW = 336.0F;
      float expY = y + 484.0F;
      super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, unlocked ? ("Cấp: " + md.level) : "Cấp: --",
            x + 28.0F, expY + 11.0F, Anchor.MIDDLE_LEFT, 20.0F, INK_TITLE);
      super.renderContext.drawTextureSized(this.barTrackTex, barX, expY, barW, 22.0F, Anchor.BOTTOM_LEFT);
      if (unlocked) {
         float expRatio = md.level >= MountCatalog.MAX_LEVEL ? 1.0F
               : (md.maxExp <= 0L ? 0.0F : Math.min(1.0F, Math.max(0.0F, (float) md.exp / (float) md.maxExp)));
         if (expRatio > 0.005F) {
            float fillW = (barW - 6.0F) * expRatio;
            super.renderContext.drawTextureSized(this.expFillTex, barX + 3.0F, expY + 3.0F, fillW, 16.0F, Anchor.BOTTOM_LEFT);
         }
      }
      String expText = !unlocked ? "Chưa mở khóa"
            : (md.level >= MountCatalog.MAX_LEVEL ? "TỐI ĐA" : formatNum(md.exp) + " / " + formatNum(md.maxExp));
      super.renderContext.drawText(FontManager.PLAIN_FONT, expText,
            barX + barW / 2.0F, expY + 11.0F, Anchor.CENTER, 14.0F, EXP_BAR_TEXT);

      // 4. Stamina Progress Bar (Blue)
      float staY = y + 452.0F;
      super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "Thể lực:",
            x + 28.0F, staY + 10.0F, Anchor.MIDDLE_LEFT, 19.0F, INK_TITLE);
      super.renderContext.drawTextureSized(this.barTrackTex, barX, staY, barW, 20.0F, Anchor.BOTTOM_LEFT);
      if (unlocked) {
         float staRatio = md.maxStamina <= 0 ? 0.0F : Math.min(1.0F, Math.max(0.0F, (float) md.stamina / (float) md.maxStamina));
         if (staRatio > 0.005F) {
            float fillW = (barW - 6.0F) * staRatio;
            super.renderContext.getShapeDrawer().drawFilledRectangle(barX + 3.0F, staY + 3.0F, fillW, 14.0F, STAMINA_FILL);
            super.renderContext.getShapeDrawer().drawFilledRectangle(barX + 3.0F, staY + 11.0F, fillW, 5.0F, STAMINA_HIGHLIGHT);
         }
      }
      String staText = unlocked ? (md.stamina + " / " + md.maxStamina) : ("-- / " + md.maxStamina);
      super.renderContext.drawText(FontManager.PLAIN_FONT, staText,
            barX + barW / 2.0F, staY + 10.0F, Anchor.CENTER, 13.5F, EXP_BAR_TEXT);

      // 5. Center Preview Stage Inset Frame
      super.renderContext.drawTextureSized(this.stageFrameTex, x + 22.0F, y + 188.0F, LEFT_W - 44.0F, 252.0F, Anchor.BOTTOM_LEFT);

      // 6. Selected Gear Info Strip (between stage & 4 gear slots)
      MountCatalog.GearDef gDef = MountCatalog.GEARS[this.selectedGearSlot];
      int gLv = md.gearLevels[this.selectedGearSlot];
      super.renderContext.getShapeDrawer().drawFilledRectangle(x + 20.0F, y + 126.0F, LEFT_W - 40.0F, 52.0F, CARD_BG);
      super.renderContext.getShapeDrawer().drawRectangle(x + 20.0F, y + 126.0F, LEFT_W - 40.0F, 52.0F, CARD_BORDER, 1.5F);
      if (unlocked) {
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, gDef.name + " (+" + gLv + ")",
               x + 30.0F, y + 163.0F, Anchor.MIDDLE_LEFT, 17.5F, INK_TITLE);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, gDef.perLevelBonus,
               x + 30.0F, y + 140.0F, Anchor.MIDDLE_LEFT, 13.5F, INK_MUTED);
      } else {
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "Trang bị Thú cưỡi (Đã khóa)",
               x + 30.0F, y + 163.0F, Anchor.MIDDLE_LEFT, 16.5F, INK_TITLE);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "Hoàn thành NV " + reqQuest + " để mở cường hóa",
               x + 30.0F, y + 140.0F, Anchor.MIDDLE_LEFT, 13.0F, INK_MUTED);
      }

      // 7. Divider line under right sub-tabs
      super.renderContext.getShapeDrawer().drawFilledRectangle(x + RIGHT_X + 22.0F, y + PANEL_H - 76.0F, RIGHT_W - 44.0F, 2.0F, DIVIDER);

      // Draw all child actors (Spine preview, buttons, gear slots, scrollpane)
      super.draw(batch, parentAlpha);

      // Locked badge sitting neatly along bottom edge of preview stage over silhouetted mount
      if (!unlocked) {
         float lockW = 340.0F;
         float lockH = 34.0F;
         float lockX = x + (LEFT_W - lockW) / 2.0F;
         float lockY = y + 196.0F;
         super.renderContext.getShapeDrawer().drawFilledRectangle(lockX, lockY, lockW, lockH, LOCK_BANNER_BG);
         super.renderContext.getShapeDrawer().drawRectangle(lockX, lockY, lockW, lockH, CARD_SELECTED_BORDER, 2.0F);
         super.renderContext.drawText(FontManager.PLAIN_FONT, "ĐÃ KHÓA • HOÀN THÀNH NV " + reqQuest,
               x + LEFT_W / 2.0F, lockY + lockH / 2.0F, Anchor.CENTER, 15.5F, GOLD_BADGE);
      }
   }

   private static String modeLabel(byte mode) {
      switch (mode) {
         case MountCatalog.MODE_RIDE:
            return "Đang cưỡi";
         case MountCatalog.MODE_FOLLOW:
            return "Đang đi theo";
         default:
            return "Đã thu hồi";
      }
   }

   private static String formatNum(long v) {
      return GameUtils.formatCompactNumber(Math.max(0L, v)).replace(',', '.');
   }

   // ──────────────────────────── Inner Widgets ────────────────────────────

   private final class MountGearSlot extends ShapeButton {
      private final int slotIndex;

      MountGearSlot(RenderContext ctx, int slotIndex) {
         super(ctx);
         this.slotIndex = slotIndex;
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         MountCatalog.GearDef def = MountCatalog.GEARS[this.slotIndex];
         boolean unlocked = GameState.mountData.isFeatureUnlocked();
         int lv = GameState.mountData.gearLevels[this.slotIndex];
         boolean selected = unlocked && MountTab.this.selectedGearSlot == this.slotIndex;

         if (!unlocked) {
            super.renderContext.setBatchColor(DISABLED_TINT);
         } else if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.LIGHT_GRAY);
         }
         NinePatchAsset frame = selected ? MountTab.this.slotSelectedBg : MountTab.this.slotNormalBg;
         float extra = selected ? 6.0F : 0.0F;
         super.renderContext.drawNinePatch(frame,
               this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() / 2.0F,
               this.getWidth() + extra, this.getHeight() + extra, Anchor.CENTER);

         TextureAsset icon = TextureAsset.obtain(def.iconPath);
         super.renderContext.drawTextureSized(icon,
               this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() / 2.0F + 6.0F,
               68.0F, 68.0F, Anchor.CENTER);
         super.renderContext.resetBatchColor();

         // Upgrade badge +N at top-right (or "Khóa" while locked)
         String badge = unlocked ? ("+" + lv) : "Khóa";
         Color badgeColor = unlocked ? (lv > 0 ? GOLD_BADGE : Color.WHITE) : Color.LIGHT_GRAY;
         super.renderContext.drawText(FontManager.PLAIN_FONT, badge,
               this.getX() + this.getWidth() - 10.0F, this.getY() + this.getHeight() - 15.0F,
               Anchor.MIDDLE_RIGHT, unlocked ? 17.0F : 13.5F, badgeColor);

         // Short gear name at bottom
         super.renderContext.drawText(FontManager.PLAIN_FONT, def.shortName,
               this.getX() + this.getWidth() / 2.0F, this.getY() + 14.0F,
               Anchor.CENTER, 13.5F, unlocked ? Color.WHITE : Color.LIGHT_GRAY);
      }
   }

   private final class SubTabButton extends ShapeButton {
      private final String label;
      private final int index;

      SubTabButton(RenderContext ctx, String label, int index) {
         super(ctx);
         this.label = label;
         this.index = index;
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         boolean unlocked = GameState.mountData.isFeatureUnlocked();
         boolean active = unlocked && MountTab.this.activeSubTab == this.index;
         Color fill = !unlocked ? SUBTAB_LOCKED_FILL : (active ? SUBTAB_ACTIVE_FILL : SUBTAB_IDLE_FILL);
         Color textColor = !unlocked ? SUBTAB_LOCKED_TEXT : (active ? SUBTAB_ACTIVE_TEXT : SUBTAB_IDLE_TEXT);
         super.renderContext.getShapeDrawer().drawFilledRectangle(this.getX(), this.getY(), this.getWidth(), this.getHeight(), fill);
         super.renderContext.getShapeDrawer().drawRectangle(this.getX(), this.getY(), this.getWidth(), this.getHeight(), SUBTAB_BORDER, active ? 2.5F : 1.5F);
         super.renderContext.drawText(FontManager.PLAIN_FONT, this.label,
               this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() / 2.0F,
               Anchor.CENTER, 19.0F, textColor);
      }
   }

   private final class MountLockedPanel extends GamePanel {
      private final MountData md;

      MountLockedPanel(RenderContext ctx, MountData md) {
         super(ctx);
         this.md = md;
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         int reqQuest = this.md.unlockRequiredQuestId > 0 ? this.md.unlockRequiredQuestId : MountCatalog.UNLOCK_REQUIRED_QUEST_ID;
         int curQuest = GameState.tutorialState != null && GameState.tutorialState.questId > 0
               ? GameState.tutorialState.questId : 1;
         int completed = Math.max(0, Math.min(reqQuest, curQuest - 1));
         float progressRatio = reqQuest > 0 ? Math.min(1.0F, Math.max(0.0F, (float) completed / (float) reqQuest)) : 0.0F;

         // 1. Top Dark-Bronze Locked Banner
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y + 422.0F, w, 64.0F, LOCK_BANNER_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y + 422.0F, w, 64.0F, PILL_BORDER, 2.0F);
         super.renderContext.drawText(FontManager.PLAIN_FONT, "TÍNH NĂNG THÚ CƯỠI CHƯA MỞ KHÓA",
               x + w / 2.0F, y + 464.0F, Anchor.CENTER, 21.5F, GOLD_BADGE);
         super.renderContext.drawText(FontManager.PLAIN_FONT, "Hoàn thành chuỗi nhiệm vụ Làng Nắng Mai để khai mở Khế Ước Linh Thú",
               x + w / 2.0F, y + 438.0F, Anchor.CENTER, 14.5F, Color.WHITE);

         // 2. Quest Requirement & Live Progress Card
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y + 258.0F, w, 150.0F, CARD_SELECTED_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y + 258.0F, w, 150.0F, CARD_SELECTED_BORDER, 2.0F);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "ĐIỀU KIỆN MỞ KHÓA",
               x + 22.0F, y + 386.0F, Anchor.MIDDLE_LEFT, 15.5F, INK_MUTED);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT,
               "Hoàn thành Nhiệm vụ " + reqQuest + ": \"" + MountCatalog.UNLOCK_QUEST_NAME + "\"",
               x + 22.0F, y + 356.0F, Anchor.MIDDLE_LEFT, 20.5F, INK_TITLE);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT,
               "Mở khóa ngay khi bước sang Nhiệm vụ " + (reqQuest + 1) + " (tiến vào Vùng 2 — Đại Ngàn Trúc Lâm).",
               x + 22.0F, y + 326.0F, Anchor.MIDDLE_LEFT, 15.0F, INK_BODY);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT,
               "Tiến độ hiện tại: Đã xong " + completed + " / " + reqQuest + " nhiệm vụ (đang làm NV " + curQuest + ")",
               x + 22.0F, y + 298.0F, Anchor.MIDDLE_LEFT, 15.5F, INK_VALUE);

         float pBarX = x + 22.0F;
         float pBarY = y + 268.0F;
         float pBarW = w - 44.0F;
         super.renderContext.drawTextureSized(MountTab.this.barTrackTex, pBarX, pBarY, pBarW, 20.0F, Anchor.BOTTOM_LEFT);
         if (progressRatio > 0.005F) {
            float fillW = (pBarW - 6.0F) * progressRatio;
            super.renderContext.drawTextureSized(MountTab.this.expFillTex, pBarX + 3.0F, pBarY + 3.0F, fillW, 14.0F, Anchor.BOTTOM_LEFT);
         }
         int pct = Math.round(progressRatio * 100.0F);
         super.renderContext.drawText(FontManager.PLAIN_FONT, pct + "% (" + completed + " / " + reqQuest + ")",
               pBarX + pBarW / 2.0F, pBarY + 10.0F, Anchor.CENTER, 13.5F, EXP_BAR_TEXT);

         // 3. Preview of Benefits Once Unlocked
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y + 62.0F, w, 182.0F, CARD_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y + 62.0F, w, 182.0F, CARD_BORDER, 1.5F);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "QUYỀN LỢI SAU KHI MỞ KHÓA THÚ CƯỠI",
               x + 22.0F, y + 222.0F, Anchor.MIDDLE_LEFT, 17.5F, INK_TITLE);
         super.renderContext.getShapeDrawer().drawFilledRectangle(x + 20.0F, y + 204.0F, w - 40.0F, 1.5F, DIVIDER);
         super.renderContext.drawText(FontManager.PLAIN_FONT, "• Nhận miễn phí Linh Thú đầu tiên: Bạch Hổ Tuyết Lĩnh",
               x + 24.0F, y + 182.0F, Anchor.MIDDLE_LEFT, 16.0F, EMERALD);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "• Cưỡi thú tăng tốc độ di chuyển ngoài bản đồ (phím tắt [M])",
               x + 24.0F, y + 152.0F, Anchor.MIDDLE_LEFT, 16.0F, INK_BODY);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "• Luyện cấp, cường hóa 4 trang bị & 4 kỹ năng cộng thẳng Lực Chiến",
               x + 24.0F, y + 122.0F, Anchor.MIDDLE_LEFT, 16.0F, INK_BODY);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "• Sưu tầm & mở khóa 8 loài Thần Thú, Linh Thú Lạc Việt",
               x + 24.0F, y + 92.0F, Anchor.MIDDLE_LEFT, 16.0F, INK_BODY);

         // 4. Bottom Status Notice
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y + 8.0F, w, 42.0F, LOCK_NOTICE_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y + 8.0F, w, 42.0F, CARD_BORDER, 1.2F);
         super.renderContext.drawText(FontManager.PLAIN_FONT,
               "Chưa cộng chỉ số nhân vật và khóa phím [M] cho đến khi hoàn thành NV " + reqQuest + ".",
               x + w / 2.0F, y + 29.0F, Anchor.CENTER, 14.5F, Color.FIREBRICK);
      }
   }

   private static final class ActionPillButton extends ShapeButton {
      private final CompositeSprite sprite = CompositeSprite.obtain("ui/10", "ui/11", "ui/12", false);
      private String title;
      private String sub;

      ActionPillButton(RenderContext ctx, String title, String sub, final Runnable onClick) {
         super(ctx);
         this.title = title;
         this.sub = sub;
         this.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               if (!ActionPillButton.this.isDisabled()) {
                  AudioManager.playSound("click", null);
                  onClick.run();
               }
            }
         });
      }

      void setLabels(String title, String sub) {
         this.title = title;
         this.sub = sub;
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         if (this.isDisabled()) {
            super.renderContext.setBatchColor(DISABLED_TINT);
         } else if (this.isPressed()) {
            super.renderContext.setBatchColor(Color.GRAY);
         }
         super.renderContext.drawCompositeSprite(this.sprite, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Anchor.BOTTOM_LEFT);
         super.renderContext.resetBatchColor();

         if (this.sub == null || this.sub.isEmpty()) {
            super.renderContext.drawText(FontManager.PLAIN_FONT, this.title,
                  this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() / 2.0F,
                  Anchor.CENTER, 17.5F, Color.WHITE);
         } else {
            super.renderContext.drawText(FontManager.PLAIN_FONT, this.title,
                  this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() * 0.66F,
                  Anchor.CENTER, 16.5F, Color.WHITE);
            super.renderContext.drawText(FontManager.PLAIN_FONT, this.sub,
                  this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() * 0.28F,
                  Anchor.CENTER, 13.0F, this.isDisabled() ? Color.LIGHT_GRAY : COST_YELLOW);
         }
      }
   }

   private static final class StatLineActor extends GamePanel {
      private final String label;
      private final String value;
      private final boolean highlightGreen;

      StatLineActor(RenderContext ctx, String label, String value, boolean highlightGreen) {
         super(ctx);
         this.label = "-" + label;
         this.value = value;
         this.highlightGreen = highlightGreen;
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, this.label,
               x + 10.0F, y + h / 2.0F, Anchor.MIDDLE_LEFT, 20.5F, INK_BODY);
         if (this.highlightGreen) {
            super.renderContext.drawText(FontManager.PLAIN_FONT, this.value,
                  x + w - 12.0F, y + h / 2.0F, Anchor.MIDDLE_RIGHT, 20.5F, EMERALD);
         } else {
            super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, this.value,
                  x + w - 12.0F, y + h / 2.0F, Anchor.MIDDLE_RIGHT, 20.5F, INK_VALUE);
         }
         super.renderContext.getShapeDrawer().drawFilledRectangle(x + 8.0F, y, w - 16.0F, 1.0F, DIVIDER);
      }
   }

   private final class SkillCard extends GamePanel {
      private final MountCatalog.SkillDef def;
      private final int currentLevel;
      private final boolean unlocked;
      private final ActionPillButton upgradeBtn;

      SkillCard(RenderContext ctx, final MountCatalog.SkillDef def, MountData md) {
         super(ctx);
         this.def = def;
         this.currentLevel = md.skillLevels[def.index];
         this.unlocked = md.level >= def.requiredMountLevel;

         String btnTitle;
         String btnSub;
         boolean disabled;
         if (!this.unlocked) {
            btnTitle = "Chưa mở";
            btnSub = "Cấp " + def.requiredMountLevel;
            disabled = true;
         } else if (this.currentLevel >= MountCatalog.MAX_SKILL_LEVEL) {
            btnTitle = "Tối đa";
            btnSub = "Lv." + MountCatalog.MAX_SKILL_LEVEL;
            disabled = true;
         } else {
            btnTitle = this.currentLevel == 0 ? "Học kỹ năng" : "Nâng cấp";
            btnSub = formatNum(MountCatalog.skillUpgradeCostGold(this.currentLevel)) + " Vàng";
            disabled = false;
         }
         this.upgradeBtn = new ActionPillButton(ctx, btnTitle, btnSub, () -> {
            ServerPacketSender.getInstance().sendMountUpgradeSkill(def.index);
         });
         this.upgradeBtn.setDisabled(disabled);
         this.upgradeBtn.setBounds(522.0F, 30.0F, 148.0F, 52.0F);
         this.addActor(this.upgradeBtn);
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y, w, h, CARD_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y, w, h, CARD_BORDER, 1.5F);

         // Icon slot
         super.renderContext.drawNinePatch(MountTab.this.slotNormalBg, x + 52.0F, y + h / 2.0F, 76.0F, 76.0F, Anchor.CENTER);
         super.renderContext.drawTextureSized(TextureAsset.obtain(this.def.iconPath), x + 52.0F, y + h / 2.0F, 56.0F, 56.0F, Anchor.CENTER);

         // Name + Level
         String head = this.def.name + "  (Lv." + this.currentLevel + "/" + MountCatalog.MAX_SKILL_LEVEL + ")";
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, head, x + 104.0F, y + h - 28.0F, Anchor.MIDDLE_LEFT, 19.5F, INK_TITLE);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, this.def.description, x + 104.0F, y + h / 2.0F - 2.0F, Anchor.MIDDLE_LEFT, 15.0F, INK_BODY);
         String req = this.unlocked ? "Hiệu lực: Đã kích hoạt" : "Yêu cầu Thú cưỡi đạt Cấp " + this.def.requiredMountLevel;
         super.renderContext.drawText(FontManager.PLAIN_FONT, req, x + 104.0F, y + 24.0F, Anchor.MIDDLE_LEFT, 14.5F,
               this.unlocked ? EMERALD : Color.FIREBRICK);

         super.draw(batch, parentAlpha);
      }
   }

   private final class ModeCard extends GamePanel {
      private final String title;
      private final String desc;
      private final boolean active;
      private final ActionPillButton selectBtn;

      ModeCard(RenderContext ctx, final byte modeValue, String title, String desc, boolean active, boolean disabled) {
         super(ctx);
         this.title = title;
         this.desc = desc;
         this.active = active;
         String btnTitle = active ? "Đang bật" : (modeValue == MountCatalog.MODE_RIDE ? "Cưỡi ngay" : "Chọn");
         String btnSub = active ? "" : (modeValue == MountCatalog.MODE_RIDE ? "Tăng tốc độ" : "");
         this.selectBtn = new ActionPillButton(ctx, btnTitle, btnSub, () -> {
            ServerPacketSender.getInstance().sendMountSetMode(modeValue);
         });
         this.selectBtn.setDisabled(active || disabled);
         this.selectBtn.setBounds(522.0F, 30.0F, 148.0F, 52.0F);
         this.addActor(this.selectBtn);
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y, w, h, this.active ? CARD_SELECTED_BG : CARD_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y, w, h, this.active ? CARD_SELECTED_BORDER : CARD_BORDER, this.active ? 2.5F : 1.5F);

         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, this.title, x + 22.0F, y + h - 30.0F, Anchor.MIDDLE_LEFT, 22.0F, INK_TITLE);
         if (this.active) {
            super.renderContext.drawText(FontManager.PLAIN_FONT, "[ĐANG KÍCH HOẠT]", x + 185.0F, y + h - 30.0F, Anchor.MIDDLE_LEFT, 15.0F, EMERALD);
         }
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, this.desc, x + 22.0F, y + 36.0F, Anchor.MIDDLE_LEFT, 15.0F, INK_BODY);
         super.draw(batch, parentAlpha);
      }
   }

   private final class StaminaCard extends GamePanel {
      private final MountData md;
      private final ActionPillButton restoreBtn;

      StaminaCard(RenderContext ctx, MountData md) {
         super(ctx);
         this.md = md;
         boolean full = md.stamina >= md.maxStamina;
         this.restoreBtn = new ActionPillButton(ctx, full ? "Đã đầy" : "Hồi thể lực",
               full ? "100/100" : formatNum(MountCatalog.RESTORE_STAMINA_GOLD) + " Vàng", () -> {
                  ServerPacketSender.getInstance().sendMountRestoreStamina();
               });
         this.restoreBtn.setDisabled(full);
         this.restoreBtn.setBounds(522.0F, 24.0F, 148.0F, 52.0F);
         this.addActor(this.restoreBtn);
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y, w, h, CARD_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y, w, h, CARD_BORDER, 1.5F);

         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "Thể lực linh thú: " + this.md.stamina + " / " + this.md.maxStamina,
               x + 22.0F, y + h - 30.0F, Anchor.MIDDLE_LEFT, 19.5F, INK_TITLE);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "Mẹo: Nhấn phím [M] ngoài bản đồ để Cưỡi / Xuống thú cực nhanh!",
               x + 22.0F, y + 28.0F, Anchor.MIDDLE_LEFT, 15.0F, INK_MUTED);
         super.draw(batch, parentAlpha);
      }
   }

   private final class SkinCard extends GamePanel {
      private final MountCatalog.SkinDef def;
      private final boolean unlocked;
      private final boolean equipped;
      private final ActionPillButton actionBtn;

      SkinCard(RenderContext ctx, final MountCatalog.SkinDef def, MountData md) {
         super(ctx);
         this.def = def;
         this.unlocked = md.isUnlocked(def.id);
         this.equipped = md.activeSkinId == def.id;

         String btnTitle;
         String btnSub;
         if (this.equipped) {
            btnTitle = "Đang dùng";
            btnSub = "";
         } else if (this.unlocked) {
            btnTitle = "Chọn cưỡi";
            btnSub = "Đã mở khóa";
         } else {
            btnTitle = "Mở khóa";
            btnSub = formatNum(def.cost) + (def.diamondCost ? " Lam thạch" : " Vàng");
         }

         this.actionBtn = new ActionPillButton(ctx, btnTitle, btnSub, () -> {
            MountTab.this.previewSkinId = -1;
            ServerPacketSender.getInstance().sendMountSelectSkin(def.id);
         });
         this.actionBtn.setDisabled(this.equipped);
         this.actionBtn.setBounds(514.0F, 26.0F, 156.0F, 52.0F);
         this.addActor(this.actionBtn);

         // Clicking anywhere on the card previews the mount LIVE in Spine on the left stage!
         this.setTouchable(Touchable.enabled);
         this.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
               if (event.getTarget() != SkinCard.this.actionBtn) {
                  AudioManager.playSound("click", null);
                  MountTab.this.previewSkinId = def.id;
                  MountTab.this.syncPreviewSkeleton();
               }
            }
         });
      }

      @Override
      public void draw(Batch batch, float parentAlpha) {
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();
         boolean previewing = MountTab.this.displayedSkinId() == this.def.id;
         super.renderContext.getShapeDrawer().drawFilledRectangle(x, y, w, h,
               (this.equipped || previewing) ? CARD_SELECTED_BG : CARD_BG);
         super.renderContext.getShapeDrawer().drawRectangle(x, y, w, h,
               (this.equipped || previewing) ? CARD_SELECTED_BORDER : CARD_BORDER, (this.equipped || previewing) ? 2.5F : 1.5F);

         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, this.def.name,
               x + 20.0F, y + h - 26.0F, Anchor.MIDDLE_LEFT, 20.5F, INK_TITLE);
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, "— " + this.def.subtitle,
               x + 250.0F, y + h - 26.0F, Anchor.MIDDLE_LEFT, 15.5F, INK_MUTED);

         super.renderContext.drawText(FontManager.PLAIN_FONT, this.def.bonusSummary,
               x + 20.0F, y + h / 2.0F - 2.0F, Anchor.MIDDLE_LEFT, 15.5F, EMERALD);

         String hint = this.equipped ? "Đang trang bị • Bấm để xem" : (previewing ? "Đang xem thử bên trái" : "Bấm vào thẻ để xem trước mô hình");
         super.renderContext.drawTextColorName(FontManager.PLAIN_FONT, hint,
               x + 20.0F, y + 20.0F, Anchor.MIDDLE_LEFT, 13.5F, INK_MUTED);

         super.draw(batch, parentAlpha);
      }
   }
}
