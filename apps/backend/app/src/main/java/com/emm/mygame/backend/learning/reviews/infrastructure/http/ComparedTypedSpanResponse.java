package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.answers.domain.TypedWordSpan;

record ComparedTypedSpanResponse(String text, boolean isExtra) {

  static ComparedTypedSpanResponse of(TypedWordSpan span) {
    return new ComparedTypedSpanResponse(span.text(), span.isExtra());
  }
}
