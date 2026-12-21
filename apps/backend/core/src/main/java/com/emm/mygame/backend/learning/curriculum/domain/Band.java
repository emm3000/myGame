package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Band {
  ONE,
  TWO,
  THREE;

  public Optional<Band> next() {
    return Arrays.stream(values()).filter(later -> later.compareTo(this) > 0).findFirst();
  }
}
