package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Band {
  ONE,
  TWO,
  THREE;

  public static Band of(int number) {
    return switch (number) {
      case 1 -> ONE;
      case 2 -> TWO;
      case 3 -> THREE;
      default -> throw new IllegalArgumentException("Band " + number + " is unknown");
    };
  }

  public Optional<Band> next() {
    return Arrays.stream(values()).filter(later -> later.compareTo(this) > 0).findFirst();
  }
}
