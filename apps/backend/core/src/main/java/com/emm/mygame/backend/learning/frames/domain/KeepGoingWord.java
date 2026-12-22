package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public record KeepGoingWord(String wordId, List<List<FrameSpan>> frames) {

  public KeepGoingWord {
    frames = frames.stream().map(List::copyOf).toList();
  }
}
