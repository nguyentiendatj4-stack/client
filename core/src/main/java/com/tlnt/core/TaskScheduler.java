package com.tlnt.core;

import java.util.concurrent.TimeUnit;

/**
 * Platform-agnostic async task scheduler for asset loading, audio crossfades, and network downloads.
 * Native platforms (Desktop, Android, iOS) lazily load {@link JvmTaskScheduler}; Web (TeaVM) injects
 * a JS {@code setTimeout}-backed implementation via {@link #setCustomScheduler(IScheduler)}.
 */
public final class TaskScheduler {
   public interface IScheduler {
      void schedule(Runnable task, long delay, TimeUnit unit);
      default void shutdownNow() {}
   }

   private static volatile IScheduler customScheduler;

   public static void setCustomScheduler(IScheduler scheduler) {
      customScheduler = scheduler;
   }

   private static IScheduler resolveScheduler() {
      IScheduler s = customScheduler;
      if (s != null) {
         return s;
      }
      synchronized (TaskScheduler.class) {
         if (customScheduler == null) {
            try {
               Class<?> cls = Class.forName("com.tlnt.core.JvmTaskScheduler");
               customScheduler = (IScheduler) cls.getDeclaredConstructor().newInstance();
            } catch (Throwable t) {
               t.printStackTrace();
               customScheduler = new IScheduler() {
                  @Override
                  public void schedule(Runnable task, long delay, TimeUnit unit) {
                     if (task != null) {
                        task.run();
                     }
                  }
               };
            }
         }
         return customScheduler;
      }
   }

   public static void schedule(final Runnable task, long delay, TimeUnit unit) {
      if (task == null) {
         return;
      }
      Runnable safe = new Runnable() {
         @Override
         public void run() {
            try {
               task.run();
            } catch (Throwable t) {
               t.printStackTrace();
            }
         }
      };
      resolveScheduler().schedule(safe, delay, unit != null ? unit : TimeUnit.MILLISECONDS);
   }

   public static void shutdownNow() {
      IScheduler s = customScheduler;
      if (s != null) {
         s.shutdownNow();
      }
   }
}
