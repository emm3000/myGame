package com.emm.mygame.backend.learning.words.infrastructure.http;

import com.emm.mygame.backend.learning.words.domain.SentenceSpan;

record SentenceSpanResponse(String text, boolean isReadWord) {

  static SentenceSpanResponse from(SentenceSpan span) {
    return new SentenceSpanResponse(span.text(), span.isReadWord());
  }
}
