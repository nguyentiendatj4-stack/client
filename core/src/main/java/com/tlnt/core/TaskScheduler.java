package com.tlnt.core;

import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bounded daemon thread pool for async asset loading, audio crossfades, and network downloads.
 * Replaces per-task {@code new Thread(...).start()} to eliminate OS thread churn, stack RAM overhead,
 * and concurrent decode RAM spikes when entering busy maps.
 */
public final class TaskScheduler {
   private static volatile ScheduledThreadPoolExecutor executor = createExecutor();

   private static ScheduledThreadPoolExecutor createExecutor() {
      int poolSize = Math.max(3, Math.min(5, Runtime.getRuntime().availableProcessors()));
      AtomicInteger seq = new AtomicInteger(1);
      ScheduledThreadPoolExecutor exec = new ScheduledThreadPoolExecutor(poolSize, new ThreadFactory() {
         @Override
         public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "LglvWorker-" + seq.getAndIncrement());
            t.setDaemon(true);
            return t;
         }
      });
      exec.setKeepAliveTime(45L, TimeUnit.SECONDS);
      exec.allowCoreThreadTimeOut(true);
      exec.setRemoveOnCancelPolicy(true);
      return exec;
   }

   public static void schedule(final Runnable task, long delay, TimeUnit unit) {
      if (task == null) {
         return;
      }
      ScheduledThreadPoolExecutor exec = executor;
      if (exec == null || exec.isShutdown()) {
         exec = createExecutor();
         executor = exec;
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
      if (delay <= 0L) {
         exec.execute(safe);
      } else {
         exec.schedule(safe, delay, unit != null ? unit : TimeUnit.MILLISECONDS);
      }
   }

   public static void shutdownNow() {
      ScheduledThreadPoolExecutor exec = executor;
      if (exec != null) {
         exec.shutdownNow();
      }
   }
}
