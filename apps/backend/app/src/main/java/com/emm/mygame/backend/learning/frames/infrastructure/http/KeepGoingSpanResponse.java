package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.frames.domain.UnsupportedSpan;

public record KeepGoingSpanResponse(String text, WordSupportResponse support, boolean isReadWord) {

  public static KeepGoingSpanResponse of(FrameSpan span, String readWordId) {
    WordSupportResponse support =
        switch (span) {
          case SupportedSpan supported -> WordSupportResponse.of(supported.support());
          case PlainSpan _, UnsupportedSpan _ -> null;
        };
    return new KeepGoingSpanResponse(span.text(), support, span.isOfWord(readWordId));
  }
}
