package com.emm.mygame.backend.platform.infrastructure.concurrent;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.SmartLifecycle;

public class AfterResponse implements SmartLifecycle {

  private static final Logger LOG = LoggerFactory.getLogger(AfterResponse.class);
  private static final int PENDING_WORK_CAP = 5;

  private final Semaphore room = new Semaphore(PENDING_WORK_CAP);
  private final Duration drainBound;
  private volatile boolean running;

  AfterResponse(Duration drainBound) {
    this.drainBound = drainBound;
  }

  @Override
  public int getPhase() {
    return WebServerApplicationContext.START_STOP_LIFECYCLE_PHASE - 1;
  }

  @Override
  public void start() {
    running = true;
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  @Override
  public void stop() {
    if (!settlesWithin(drainBound)) {
      LOG.warn("shutdown DeferredWorkAbandoned {}", PENDING_WORK_CAP - room.availablePermits());
    }
    running = false;
  }

  public void defer(String name, Runnable work) {
    if (!room.tryAcquire()) {
      LOG.warn("deferred work dropped");
      return;
    }
    Thread.ofVirtual().start(() -> run(name, work));
  }

  public boolean settlesWithin(Duration bound) {
    try {
      boolean hasSettled =
          room.tryAcquire(PENDING_WORK_CAP, bound.toMillis(), TimeUnit.MILLISECONDS);
      if (hasSettled) {
        room.release(PENDING_WORK_CAP);
      }
      return hasSettled;
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private void run(String name, Runnable work) {
    try {
      work.run();
    } catch (Exception | Error failure) {
      LOG.error("{} {}", name, failure.getClass().getSimpleName());
    } finally {
      room.release();
    }
  }
}
