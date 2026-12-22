package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.util.Arrays;

final class WireBand {

  private WireBand() {}

  static Band toBand(double number) {
    return Arrays.stream(Band.values())
        .filter(band -> band.number() == number)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Band " + number + " is unknown"));
  }
}
