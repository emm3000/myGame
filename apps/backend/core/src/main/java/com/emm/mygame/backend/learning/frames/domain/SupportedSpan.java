package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;

public record SupportedSpan(String text, String wordId, WordSupport support) implements FrameSpan {

  @Override
  public boolean isOfWord(String otherWordId) {
    return wordId.equals(otherWordId);
  }
}
