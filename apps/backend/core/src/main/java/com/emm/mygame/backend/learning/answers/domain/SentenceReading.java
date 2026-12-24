package com.emm.mygame.backend.learning.answers.domain;

import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

public record SentenceReading(List<String> tokens) {

  private static final String JAVASCRIPT_SPACES =
      "\\t-\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF";
  private static final Pattern WORD_OR_MARK =
      Pattern.compile("[\\p{L}\\p{M}\\p{N}]+|[^\\p{L}\\p{M}\\p{N}" + JAVASCRIPT_SPACES + "]");
  private static final Pattern NOT_A_SPACE = Pattern.compile("[^" + JAVASCRIPT_SPACES + "]");

  public SentenceReading {
    tokens = List.copyOf(tokens);
  }

  public static SentenceReading of(String sentence) {
    String straightened = withStraightQuotes(sentence).toLowerCase(Locale.ROOT);
    return new SentenceReading(
        WORD_OR_MARK.matcher(straightened).results().map(MatchResult::group).toList());
  }

  public static boolean isBlank(String sentence) {
    return !NOT_A_SPACE.matcher(sentence).find();
  }

  private static String withStraightQuotes(String sentence) {
    return sentence
        .replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201C', '"')
        .replace('\u201D', '"');
  }
}
