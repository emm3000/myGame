package com.emm.mygame.backend.platform.infrastructure.concurrent;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class HeldWork implements Runnable {

  private static final Duration STARTS_WITHIN = Duration.ofSeconds(5);

  private final CompletableFuture<Thread> runner = new CompletableFuture<>();
  private final CountDownLatch released = new CountDownLatch(1);

  @Override
  public void run() {
    runner.complete(Thread.currentThread());
    try {
      released.await();
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  HeldWork started() {
    startedRunner();
    return this;
  }

  void release() {
    released.countDown();
  }

  void releaseAndEnd() throws InterruptedException {
    release();
    if (!startedRunner().join(STARTS_WITHIN)) {
      throw new AssertionError("The released work did not end");
    }
  }

  boolean startsSoon() {
    try {
      runner.get(STARTS_WITHIN.toSeconds(), TimeUnit.SECONDS);
      return true;
    } catch (InterruptedException | ExecutionException | TimeoutException neverStarted) {
      return false;
    }
  }

  boolean hasStarted() {
    return runner.isDone();
  }

  private Thread startedRunner() {
    return runner.orTimeout(STARTS_WITHIN.toSeconds(), TimeUnit.SECONDS).join();
  }
}
