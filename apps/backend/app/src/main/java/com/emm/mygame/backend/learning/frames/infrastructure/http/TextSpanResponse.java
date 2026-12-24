package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;

public record TextSpanResponse(String text, WordSupportResponse support) {

  public static TextSpanResponse from(FrameSpan span) {
    return new TextSpanResponse(span.text(), WordSupportResponse.findIn(span).orElse(null));
  }
}
