package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;

final class BandStartMapper {

  private BandStartMapper() {}

  static BandStart toDomain(BandStartEntity entity) {
    return new BandStart(Band.of(entity.id().band()), entity.startedAt());
  }

  static int storedNumberOf(Band band) {
    return switch (band) {
      case ONE -> 1;
      case TWO -> 2;
      case THREE -> 3;
    };
  }
}
