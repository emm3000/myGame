package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.util.Arrays;

final class WireBand {

  private WireBand() {}

  static int numberOf(Band band) {
    return switch (band) {
      case ONE -> 1;
      case TWO -> 2;
      case THREE -> 3;
    };
  }

  static Band bandOf(double number) {
    return Arrays.stream(Band.values())
        .filter(band -> numberOf(band) == number)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Band " + number + " is unknown"));
  }
}
