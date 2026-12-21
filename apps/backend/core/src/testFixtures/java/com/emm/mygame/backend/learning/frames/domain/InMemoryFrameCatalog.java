package com.emm.mygame.backend.learning.frames.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InMemoryFrameCatalog implements FrameCatalog {

  private record FrameOfWord(String wordId, String frame) {}

  private final Map<FrameOfWord, List<FrameToken>> tokens = new HashMap<>();

  public void addFrame(String wordId, FrameToken... frameTokens) {
    List<FrameToken> added = List.of(frameTokens);
    String frame = String.join("", added.stream().map(FrameToken::text).toList());
    tokens.put(new FrameOfWord(wordId, frame), added);
  }

  @Override
  public List<FrameToken> tokensOrWholeFrameOf(String wordId, String frame) {
    return tokens.getOrDefault(new FrameOfWord(wordId, frame), List.of(new PlainText(frame)));
  }
}
