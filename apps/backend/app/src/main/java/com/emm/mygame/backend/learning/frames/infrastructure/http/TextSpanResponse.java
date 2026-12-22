package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.frames.domain.UnsupportedSpan;

record TextSpanResponse(String text, WordSupportResponse support) {

  static TextSpanResponse from(FrameSpan span) {
    return switch (span) {
      case SupportedSpan supported ->
          new TextSpanResponse(supported.text(), WordSupportResponse.of(supported.support()));
      case PlainSpan plain -> new TextSpanResponse(plain.text(), null);
      case UnsupportedSpan unsupported -> new TextSpanResponse(unsupported.text(), null);
    };
  }
}
