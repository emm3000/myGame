package com.emm.mygame.backend.learning.answers.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

record WrittenSentence(List<WrittenSpan> spans, List<String> tokens) {

  private static final Pattern WORD_OR_TEXT_BETWEEN =
      Pattern.compile("[\\p{L}\\p{M}\\p{N}'\u2018\u2019]+|[^\\p{L}\\p{M}\\p{N}'\u2018\u2019]+");
  private static final Pattern COMPARED_TOKEN = Pattern.compile("'|[\\p{L}\\p{M}\\p{N}]+");

  WrittenSentence {
    spans = List.copyOf(spans);
    tokens = List.copyOf(tokens);
  }

  static WrittenSentence of(String sentence) {
    List<WrittenSpan> spans = new ArrayList<>();
    List<String> tokens = new ArrayList<>();
    for (String text : textsOf(sentence)) {
      List<String> spanTokens = comparedTokensOf(text);
      spans.add(new WrittenSpan(text, tokens.size(), spanTokens.size()));
      tokens.addAll(spanTokens);
    }
    return new WrittenSentence(spans, tokens);
  }

  private static List<String> textsOf(String sentence) {
    return WORD_OR_TEXT_BETWEEN.matcher(sentence).results().map(MatchResult::group).toList();
  }

  private static List<String> comparedTokensOf(String text) {
    return SentenceReading.of(text).tokens().stream()
        .filter(token -> COMPARED_TOKEN.matcher(token).matches())
        .toList();
  }
}
