package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;

final class BandStartMapper {

  private BandStartMapper() {}

  static BandStart toDomain(BandStartEntity entity) {
    return new BandStart(bandOf(entity.id().band()), entity.startedAt());
  }

  static Band bandOf(int storedNumber) {
    return switch (storedNumber) {
      case 1 -> Band.ONE;
      case 2 -> Band.TWO;
      case 3 -> Band.THREE;
      default -> throw new IllegalStateException("Stored band " + storedNumber + " is unknown");
    };
  }

  static int storedNumberOf(Band band) {
    return switch (band) {
      case ONE -> 1;
      case TWO -> 2;
      case THREE -> 3;
    };
  }
}
