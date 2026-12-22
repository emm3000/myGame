package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import java.util.Locale;

final class EnumLabel {

  private EnumLabel() {}

  static String of(Enum<?> value) {
    return value.name().toLowerCase(Locale.ROOT);
  }
}
