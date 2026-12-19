package com.tlnt.core;

import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Default JVM bounded daemon thread pool for Desktop, Android, and iOS.
 * Kept in a separate class (loaded lazily via {@link Class#forName}) so TeaVM Web builds
 * never pull {@link ScheduledThreadPoolExecutor} into browser JS output.
 */
public final class JvmTaskScheduler implements TaskScheduler.IScheduler {
   private volatile ScheduledThreadPoolExecutor executor = createExecutor();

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

   @Override
   public void schedule(Runnable task, long delay, TimeUnit unit) {
      ScheduledThreadPoolExecutor exec = this.executor;
      if (exec == null || exec.isShutdown()) {
         exec = createExecutor();
         this.executor = exec;
      }
      if (delay <= 0L) {
         exec.execute(task);
      } else {
         exec.schedule(task, delay, unit != null ? unit : TimeUnit.MILLISECONDS);
      }
   }

   @Override
   public void shutdownNow() {
      ScheduledThreadPoolExecutor exec = this.executor;
      if (exec != null) {
         exec.shutdownNow();
      }
   }
}
