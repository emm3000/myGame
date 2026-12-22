package com.emm.mygame.backend.learning.frames.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class InMemoryFrameCatalog implements FrameCatalog {

  private record FrameOfWord(String wordId, String frame) {}

  private final Map<FrameOfWord, List<FrameToken>> tokens = new HashMap<>();
  private final Map<String, Set<String>> answerForms = new HashMap<>();

  public void addFrame(String wordId, FrameToken... frameTokens) {
    List<FrameToken> added = List.of(frameTokens);
    String frame = String.join("", added.stream().map(FrameToken::text).toList());
    tokens.put(new FrameOfWord(wordId, frame), added);
  }

  public void addAnswerForms(String wordId, String... forms) {
    answerForms.put(wordId, Set.of(forms));
  }

  @Override
  public List<FrameToken> findTokensOrWholeFrame(String wordId, String frame) {
    return tokens.getOrDefault(new FrameOfWord(wordId, frame), List.of(new PlainText(frame)));
  }

  @Override
  public Set<String> findAnswerForms(String wordId) {
    return answerForms.getOrDefault(wordId, Set.of());
  }
}
