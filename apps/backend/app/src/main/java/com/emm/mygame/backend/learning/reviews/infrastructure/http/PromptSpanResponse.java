package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.frames.domain.UnsupportedSpan;
import com.emm.mygame.backend.learning.frames.infrastructure.http.WordSupportResponse;

record PromptSpanResponse(String text, WordSupportResponse support) {

  static PromptSpanResponse from(FrameSpan span) {
    return switch (span) {
      case SupportedSpan supported ->
          new PromptSpanResponse(supported.text(), WordSupportResponse.of(supported.support()));
      case PlainSpan plain -> new PromptSpanResponse(plain.text(), null);
      case UnsupportedSpan unsupported -> new PromptSpanResponse(unsupported.text(), null);
    };
  }
}
