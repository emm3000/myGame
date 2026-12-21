package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

record AggregatedBandStart(int band, Instant startedAt) {

  BandStart toDomain() {
    return new BandStart(Band.of(band), startedAt.truncatedTo(ChronoUnit.MILLIS));
  }
}
