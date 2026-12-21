package com.emm.mygame.backend.learning.frames.domain;

public record UnsupportedSpan(String text, String wordId) implements FrameSpan {

  @Override
  public boolean isOfWord(String otherWordId) {
    return wordId.equals(otherWordId);
  }
}
