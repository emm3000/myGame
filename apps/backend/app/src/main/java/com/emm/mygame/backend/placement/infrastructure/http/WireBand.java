package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.Band;

final class WireBand {

  private WireBand() {}

  static int numberOf(Band band) {
    return switch (band) {
      case ONE -> 1;
      case TWO -> 2;
      case THREE -> 3;
    };
  }
}
