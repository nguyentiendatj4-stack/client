package com.badlogic.gdx.backends.lwjgl3;

import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.Array;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;

import java.util.HashMap;
import java.util.Map;

/**
 * Complete LWJGL3 Cursor implementation matching gdx-backend-lwjgl3 bytecode calls.
 * Restores the class stripped from the original shaded client JAR so Desktop exits cleanly with 0 crash.
 */
public class Lwjgl3Cursor implements Cursor {
   static final Array<Lwjgl3Cursor> cursors = new Array<>();
   static final Map<SystemCursor, Long> systemCursors = new HashMap<>();

   final Lwjgl3Window window;
   Pixmap pixmapCopy;
   GLFWImage glfwImage;
   final long glfwCursor;

   Lwjgl3Cursor(Lwjgl3Window window, Pixmap pixmap, int xHotspot, int yHotspot) {
      this.window = window;
      if (pixmap == null) {
         this.glfwCursor = 0L;
         return;
      }
      this.pixmapCopy = new Pixmap(pixmap.getWidth(), pixmap.getHeight(), Pixmap.Format.RGBA8888);
      this.pixmapCopy.setBlending(Pixmap.Blending.None);
      this.pixmapCopy.drawPixmap(pixmap, 0, 0);
      this.glfwImage = GLFWImage.malloc();
      this.glfwImage.width(this.pixmapCopy.getWidth());
      this.glfwImage.height(this.pixmapCopy.getHeight());
      this.glfwImage.pixels(this.pixmapCopy.getPixels());
      this.glfwCursor = GLFW.glfwCreateCursor(this.glfwImage, xHotspot, yHotspot);
      cursors.add(this);
   }

   @Override
   public void dispose() {
      if (this.pixmapCopy == null) {
         return;
      }
      cursors.removeValue(this, true);
      this.pixmapCopy.dispose();
      this.pixmapCopy = null;
      if (this.glfwImage != null) {
         this.glfwImage.free();
         this.glfwImage = null;
      }
      if (this.glfwCursor != 0L) {
         GLFW.glfwDestroyCursor(this.glfwCursor);
      }
   }

   static void dispose(Lwjgl3Window window) {
      for (int i = cursors.size - 1; i >= 0; i--) {
         Lwjgl3Cursor cursor = cursors.get(i);
         if (cursor.window == window) {
            cursor.dispose();
         }
      }
   }

   static void disposeSystemCursors() {
      for (long handle : systemCursors.values()) {
         if (handle != 0L) {
            GLFW.glfwDestroyCursor(handle);
         }
      }
      systemCursors.clear();
   }

   static void setSystemCursor(long windowHandle, SystemCursor systemCursor) {
      Long glfwCursorHandle = systemCursors.get(systemCursor);
      if (glfwCursorHandle == null) {
         int shape = GLFW.GLFW_ARROW_CURSOR;
         if (systemCursor == SystemCursor.Crosshair) {
            shape = GLFW.GLFW_CROSSHAIR_CURSOR;
         } else if (systemCursor == SystemCursor.Hand) {
            shape = GLFW.GLFW_HAND_CURSOR;
         } else if (systemCursor == SystemCursor.HorizontalResize) {
            shape = GLFW.GLFW_HRESIZE_CURSOR;
         } else if (systemCursor == SystemCursor.VerticalResize) {
            shape = GLFW.GLFW_VRESIZE_CURSOR;
         } else if (systemCursor == SystemCursor.Ibeam) {
            shape = GLFW.GLFW_IBEAM_CURSOR;
         }
         glfwCursorHandle = GLFW.glfwCreateStandardCursor(shape);
         systemCursors.put(systemCursor, glfwCursorHandle);
      }
      GLFW.glfwSetCursor(windowHandle, glfwCursorHandle);
   }
}
