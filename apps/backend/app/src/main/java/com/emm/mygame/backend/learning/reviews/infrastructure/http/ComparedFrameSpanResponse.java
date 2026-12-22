package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.answers.domain.FrameWordSpan;

record ComparedFrameSpanResponse(String text, boolean isMissed) {

  static ComparedFrameSpanResponse of(FrameWordSpan span) {
    return new ComparedFrameSpanResponse(span.text(), span.isMissed());
  }
}
