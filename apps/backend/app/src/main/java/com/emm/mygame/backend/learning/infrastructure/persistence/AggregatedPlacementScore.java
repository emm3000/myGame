package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

record AggregatedPlacementScore(int band, int score, Instant takenAt) {

  PlacementScore toDomain() {
    return new PlacementScore(Band.of(band), score, takenAt.truncatedTo(ChronoUnit.MILLIS));
  }
}
