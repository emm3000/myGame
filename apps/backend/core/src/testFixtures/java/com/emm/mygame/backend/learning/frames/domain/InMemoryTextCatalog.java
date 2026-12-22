package com.emm.mygame.backend.learning.frames.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InMemoryTextCatalog implements TextCatalog {

  private record SentenceOfText(String textId, String sentence) {}

  private final List<Text> texts = new ArrayList<>();
  private final Map<SentenceOfText, List<FrameToken>> tokens = new HashMap<>();

  public void addText(Text text) {
    texts.add(text);
  }

  public void linkSentence(String textId, FrameToken... sentenceTokens) {
    List<FrameToken> linked = List.of(sentenceTokens);
    String sentence = String.join("", linked.stream().map(FrameToken::text).toList());
    tokens.put(new SentenceOfText(textId, sentence), linked);
  }

  @Override
  public List<Text> texts() {
    return List.copyOf(texts);
  }

  @Override
  public List<FrameToken> findTokensOrWholeSentence(String textId, String sentence) {
    return tokens.getOrDefault(
        new SentenceOfText(textId, sentence), List.of(new PlainText(sentence)));
  }
}
