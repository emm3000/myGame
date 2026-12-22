package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

public final class WholeDays {

  private static final long MILLISECONDS_PER_DAY = 86_400_000;

  private WholeDays() {}

  public static long between(Instant earlier, Instant later) {
    return Math.floorDiv(later.toEpochMilli() - earlier.toEpochMilli(), MILLISECONDS_PER_DAY);
  }
}
