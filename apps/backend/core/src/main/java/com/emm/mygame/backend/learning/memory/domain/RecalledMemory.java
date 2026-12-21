package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

public record RecalledMemory(
    double stability, double difficulty, Instant lastReviewAt, MemoryRating lastRating) {

  public RecalledMemory {
    boolean isStabilityValid = Double.isFinite(stability) && stability > 0;
    if (!isStabilityValid) {
      throw new IllegalArgumentException("a stability is a finite number over 0");
    }
    boolean isDifficultyValid =
        difficulty >= DifficultyFormula.LOWEST && difficulty <= DifficultyFormula.HIGHEST;
    if (!isDifficultyValid) {
      throw new IllegalArgumentException("a difficulty goes from 1 to 10");
    }
  }
}
