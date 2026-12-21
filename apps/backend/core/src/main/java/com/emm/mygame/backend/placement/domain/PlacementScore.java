package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.time.Instant;

public record PlacementScore(Band band, int score, Instant takenAt) {

  private static final int PASSING_SCORE = 29;

  public boolean isPlacedOut() {
    return score >= PASSING_SCORE;
  }
}
