package com.tlnt.ui.dialog;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.tlnt.core.GameDataLoader;
import com.tlnt.core.GameMain;
import com.tlnt.model.download.DownloadEntry;
import com.tlnt.net.task.ServerPacketSender;
import com.tlnt.ui.window.WindowType;
import com.tlnt.util.FileStorage;
import com.tlnt.util.HttpClient;

/**
 * Downloads the queued files one by one; each file is extracted right after it finishes downloading and only then removed from the queue.
 * On an error (network, corrupt file, out of storage...) it stops, reports it on the dialog and lets the player press "Download" to resume
 * from the unfinished file — previously an error killed the thread silently and the loading screen stayed frozen forever.
 */
public final class ResourceDownloadTask implements Runnable {
   public final com.tlnt.ui.dialog.LoadingDialog loadingDialog;

   public ResourceDownloadTask(LoadingDialog loadingDialog) {
      this.loadingDialog = loadingDialog;
   }

   @Override
   public final void run() {
      LoadingDialog dialog = this.loadingDialog;

      try {
         while (true) {
            DownloadEntry entry;
            synchronized (dialog) {
               if (dialog.taskQueue.isEmpty()) {
                  break;
               }

               entry = dialog.taskQueue.first();
            }

            FileHandle tempFile = FileStorage.getExternalFile("temp/" + entry.fileName);
            String downloadUrl = entry.getDownloadUrl();
            String bustedUrl = downloadUrl + (downloadUrl.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
            if (!HttpClient.downloadToFile(bustedUrl, 5, tempFile, new DownloadProgressUpdater(this), null)) {
               dialog.fail("Lỗi tải dữ liệu - kiểm tra mạng rồi bấm Tải");
               return;
            }

            boolean extracted = FileStorage.extractZip(tempFile, "");
            tempFile.delete();
            if (!extracted) {
               dialog.fail("Lỗi giải nén (thiếu bộ nhớ?) - bấm Tải để thử lại");
               return;
            }

            GameDataLoader.recordDownloadedEntry(entry.fileName, entry.fileSize);

            synchronized (dialog) {
               dialog.taskQueue.removeFirst();
               dialog.doneFiles++;
            }
         }

         FileStorage.writeFile("version/resources", dialog.loadingCategory.getBytes());
         GameDataLoader.resourcesVersion = dialog.loadingCategory;
         final boolean wasInGame = dialog.wasInGameBeforeUpdate;
         final WindowType targetWindow = (dialog.returnWindow != null && !wasInGame) ? dialog.returnWindow : WindowType.LOGIN_PANEL;
         dialog.wasInGameBeforeUpdate = false;
         dialog.returnWindow = WindowType.LOGIN_PANEL;
         dialog.downloading = false;
         GameDataLoader.clearCachesForHotReload();
         Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
               if (wasInGame) {
                  try {
                     ServerPacketSender.getInstance().disconnect();
                  } catch (Throwable ignored) {
                  }
               }
               if (GameMain.instance != null && GameMain.instance.getGameScreen() != null
                     && GameMain.instance.getGameScreen().active != null) {
                  GameMain.instance.showGameScreen();
                  GameMain.instance.getGameScreen().active.showDialog(targetWindow);
               }
               GameMain.postFloatingMessage(wasInGame
                  ? "Cập nhật xong! Bấm Đăng nhập để vào bản mới."
                  : "Cập nhật hoàn tất! Tài nguyên đã sẵn sàng.");
            }
         });
      } catch (Throwable t) {
         t.printStackTrace();
         dialog.fail("Lỗi tải dữ liệu - bấm Tải để thử lại");
      }
   }
}
