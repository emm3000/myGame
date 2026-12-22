package com.emm.mygame.backend.learning.answers.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public record NormalizedAnswer(String text) {

  private static final Pattern SPACES =
      Pattern.compile(
          "[\\t\\n\\x0B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+");
  private static final Pattern OUTER_SPACE = Pattern.compile("\\A | \\z");

  public NormalizedAnswer {
    String composed = Normalizer.normalize(text, Normalizer.Form.NFC).replace('\u2019', '\'');
    String singleSpaced = SPACES.matcher(composed).replaceAll(" ");
    text = OUTER_SPACE.matcher(singleSpaced).replaceAll("").toLowerCase(Locale.ROOT);
  }
}
