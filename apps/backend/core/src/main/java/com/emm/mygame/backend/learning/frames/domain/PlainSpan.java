package com.emm.mygame.backend.learning.frames.domain;

public record PlainSpan(String text) implements FrameSpan {

  @Override
  public boolean isOfWord(String wordId) {
    return false;
  }
}
