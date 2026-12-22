package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Band {
  ONE(1),
  TWO(2),
  THREE(3);

  private final int number;

  Band(int number) {
    this.number = number;
  }

  public static Band of(int number) {
    return Arrays.stream(values())
        .filter(band -> band.number == number)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Band " + number + " is unknown"));
  }

  public int number() {
    return number;
  }

  public Optional<Band> next() {
    return Arrays.stream(values()).filter(later -> later.compareTo(this) > 0).findFirst();
  }
}
