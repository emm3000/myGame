package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public record TextReading(String id, String title, List<List<FrameSpan>> sentences) {

  public TextReading {
    sentences = sentences.stream().map(List::copyOf).toList();
  }
}
