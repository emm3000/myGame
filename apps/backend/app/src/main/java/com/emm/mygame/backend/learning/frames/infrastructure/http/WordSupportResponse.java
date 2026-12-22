package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.scaffold.domain.SupportLanguage;
import com.emm.mygame.backend.learning.scaffold.domain.SupportPlace;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;

public record WordSupportResponse(String shown, String text, String language) {

  public static WordSupportResponse of(WordSupport support) {
    return new WordSupportResponse(
        shownAt(support.shown()), support.text(), languageCodeOf(support.language()));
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
