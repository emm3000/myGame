package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.frames.domain.UnsupportedSpan;
import com.emm.mygame.backend.learning.scaffold.domain.SupportLanguage;
import com.emm.mygame.backend.learning.scaffold.domain.SupportPlace;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import java.util.Optional;

public record WordSupportResponse(String shown, String text, String language) {

  public static WordSupportResponse of(WordSupport support) {
    return new WordSupportResponse(
        shownAt(support.shown()), support.text(), languageCodeOf(support.language()));
  }

  static Optional<WordSupportResponse> findIn(FrameSpan span) {
    return switch (span) {
      case SupportedSpan supported -> Optional.of(of(supported.support()));
      case PlainSpan _, UnsupportedSpan _ -> Optional.empty();
    };
  }

  private static String shownAt(SupportPlace place) {
    return switch (place) {
      case BESIDE -> "beside";
      case ON_TAP -> "onTap";
    };
  }

  private static String languageCodeOf(SupportLanguage language) {
    return switch (language) {
      case ES -> "es";
      case EN -> "en";
    };
  }
}
