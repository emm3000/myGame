package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;

public record FrameSpanResponse(String text, WordSupportResponse support, boolean isReadWord) {

  public static FrameSpanResponse of(FrameSpan span, String readWordId) {
    return new FrameSpanResponse(
        span.text(), WordSupportResponse.findIn(span).orElse(null), span.isOfWord(readWordId));
  }
}
