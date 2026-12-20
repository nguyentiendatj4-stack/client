package com.tlnt.ui.dialog;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Queue;
import com.tlnt.core.GameMain;
import com.tlnt.core.TaskScheduler;
import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.engine.WorldConfig;
import com.tlnt.engine.render.RenderContext;
import com.tlnt.engine.util.NamedPair;
import com.tlnt.model.download.DownloadEntry;
import com.tlnt.thirdparty.spine.AnimationState;
import com.tlnt.thirdparty.spine.Skeleton;
import com.tlnt.thirdparty.spine.utils.SpineSkeletonActor;
import com.tlnt.ui.window.WindowType;
import com.tlnt.util.GameUtils;
import java.util.concurrent.TimeUnit;

public final class LoadingDialog extends SlideInDialog {
   public LoadingTitlePanel titlePanel;
   public String progressText = "";
   public String loadingCategory;
   public int totalCount;
   public int currentIndex;
   public Queue<DownloadEntry> taskQueue;
   // A ResourceDownloadTask is already running: pressing "Download" repeatedly does not spawn more threads (previously several threads shared
   // one non-thread-safe queue -> lost files / empty-queue errors -> the loading screen froze).
   public volatile boolean downloading;
   // Files done / total files: shown next to the size so players can see progress (the text does not flip back and forth).
   public int doneFiles;
   public int fileTotal;
   public volatile boolean wasInGameBeforeUpdate;
   public volatile WindowType returnWindow = WindowType.LOGIN_PANEL;
   public volatile float bytesPerSecond;
   public volatile boolean hasError;
   private long speedWindowStartMs;
   private long speedWindowBytes;

   public LoadingDialog(RenderContext renderContext) {
      super(renderContext, WindowType.DOWNLOAD_RESOURCES_PANEL);
      this.titlePanel = new LoadingTitlePanel(this, super.renderContext);
      this.titlePanel.setSize(1009.0F, 379.0F);
      this.repositionForViewport();
      this.addActor(this.titlePanel);
      SpineSkeletonActor logoActor;
      (logoActor = new SpineSkeletonActor()).setRenderer(super.renderContext.getSkeletonRenderer());
      NamedPair skeletonPair = SkeletonLoader.obtainSkeleton("ui/logo", 100.0F, new SkeletonLoader.AnimationMixConfig());
      logoActor.setAnimationState((AnimationState)skeletonPair.first);
      logoActor.setSkeleton((Skeleton)skeletonPair.second);
      AnimationState animState = logoActor.getAnimationState();
      String animationName = "animation";
      animState.setAnimation(0, animationName, true);
      logoActor.setPosition(this.titlePanel.getWidth() / 2.0F, this.titlePanel.getHeight() - 50.0F, 2);
      this.titlePanel.addActor(logoActor);
      LoadingDialogButton downloadButton;
      (downloadButton = new LoadingDialogButton(this, "Tải", super.renderContext)).setSize(180.0F, 60.0F);
      downloadButton.setPosition(308.5F, 106.0F);
      this.titlePanel.addActor(downloadButton);
      downloadButton.addListener(new StartDownloadClickListener(this));
      LoadingDialogButton closeButton;
      (closeButton = new LoadingDialogButton(this, "Đóng", super.renderContext)).setSize(180.0F, 60.0F);
      closeButton.setPosition(520.5F, 106.0F);
      this.titlePanel.addActor(closeButton);
      closeButton.addListener(new ClickListener() {
         @Override
         public void clicked(InputEvent event, float x, float y) {
            if (!LoadingDialog.this.downloading && GameMain.instance != null) {
               if (LoadingDialog.this.wasInGameBeforeUpdate && GameMain.instance.getLoginScreen() != null) {
                  GameMain.instance.showLoginScreen();
               } else if (GameMain.instance.getGameScreen() != null && GameMain.instance.getGameScreen().active != null) {
                  WindowType target = LoadingDialog.this.returnWindow != null ? LoadingDialog.this.returnWindow : WindowType.LOGIN_PANEL;
                  GameMain.instance.getGameScreen().active.showDialog(target);
               }
            }
         }
      });
   }

   public final void repositionForViewport() {
      if (this.titlePanel != null) {
         this.titlePanel.setPosition((float)WorldConfig.VIEWPORT_WIDTH * 0.5F, (float)WorldConfig.VIEWPORT_HEIGHT / 1.72F, 1);
      }
   }

   public final synchronized void startLoading(Queue<DownloadEntry> taskQueue, int totalCount, String loadingCategory) {
      if (this.downloading) {
         return;
      }

      this.taskQueue = taskQueue;
      this.totalCount = totalCount;
      this.fileTotal = taskQueue.size;
      this.doneFiles = 0;
      this.currentIndex = 0;
      this.bytesPerSecond = 0.0F;
      this.hasError = false;
      this.speedWindowStartMs = 0L;
      this.speedWindowBytes = 0L;
      this.loadingCategory = loadingCategory;
      this.progressText = "Gói bản đồ, nhân vật & âm thanh HD (" + GameUtils.formatFileSize((long)this.totalCount) + ")";
   }

   public synchronized void processNextTask() {
      if (!this.downloading && this.taskQueue != null && !this.taskQueue.isEmpty()) {
         this.downloading = true;
         this.hasError = false;
         this.speedWindowStartMs = System.currentTimeMillis();
         this.speedWindowBytes = 0L;
         this.bytesPerSecond = 0.0F;
         // Resume after an error: finished files are no longer in the queue, progress starts from what is already done.
         int remaining = 0;
         for (DownloadEntry entry : this.taskQueue) {
            remaining += entry.fileSize;
         }

         this.currentIndex = Math.max(0, this.totalCount - remaining);
         this.doneFiles = this.fileTotal - this.taskQueue.size;
         this.updateProgressText();
         TaskScheduler.schedule(new ResourceDownloadTask(this), 0L, TimeUnit.MILLISECONDS);
      }
   }

   public void recordBytesDelta(int bytes) {
      if (bytes <= 0) {
         return;
      }
      long now = System.currentTimeMillis();
      if (this.speedWindowStartMs == 0L) {
         this.speedWindowStartMs = now;
      }
      this.speedWindowBytes += bytes;
      long elapsedMs = now - this.speedWindowStartMs;
      if (elapsedMs >= 500L) {
         float inst = (float)this.speedWindowBytes * 1000.0F / (float)elapsedMs;
         this.bytesPerSecond = this.bytesPerSecond <= 0.0F ? inst : (this.bytesPerSecond * 0.6F + inst * 0.4F);
         this.speedWindowStartMs = now;
         this.speedWindowBytes = 0L;
      }
   }

   public float getProgressRatio() {
      if (this.totalCount <= 0) {
         return 0.0F;
      }
      return Math.max(0.0F, Math.min(1.0F, (float)this.currentIndex / (float)this.totalCount));
   }

   /** One fixed line for both downloading and extracting: "45 MB / 225 MB • 6.2 MB/s (12/29)". */
   public void updateProgressText() {
      StringBuilder sb = new StringBuilder();
      sb.append(GameUtils.formatFileSize((long)this.currentIndex))
        .append(" / ")
        .append(GameUtils.formatFileSize((long)this.totalCount));
      if (this.bytesPerSecond > 1024.0F) {
         sb.append(" | ").append(GameUtils.formatFileSize((long)this.bytesPerSecond)).append("/s");
      }
      if (this.fileTotal > 0) {
         sb.append("  (").append(Math.min(this.doneFiles + 1, this.fileTotal)).append("/").append(this.fileTotal).append(")");
      }
      this.progressText = sb.toString();
   }

   /** The download thread stopped on an error: show the message and allow pressing "Download" again. */
   public void fail(String message) {
      this.progressText = message;
      this.downloading = false;
      this.hasError = true;
      this.bytesPerSecond = 0.0F;
   }

}
