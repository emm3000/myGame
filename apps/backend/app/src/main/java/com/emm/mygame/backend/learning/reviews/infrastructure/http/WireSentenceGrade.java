package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;
import com.fasterxml.jackson.annotation.JsonCreator;

enum WireSentenceGrade {
  CLOSE,
  MISSED;

  @JsonCreator
  static WireSentenceGrade read(String word) {
    return switch (word) {
      case "close" -> CLOSE;
      case "missed" -> MISSED;
      default -> throw new IllegalArgumentException("a grade is close or missed");
    };
  }

  SentenceGrade toGrade() {
    return switch (this) {
      case CLOSE -> SentenceGrade.CLOSE;
      case MISSED -> SentenceGrade.MISSED;
    };
  }
}
