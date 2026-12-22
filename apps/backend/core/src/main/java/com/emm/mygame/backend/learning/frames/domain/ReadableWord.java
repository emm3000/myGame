package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import java.util.List;

public record ReadableWord(String wordId, String word, WordSupport support, List<FrameSpan> frame) {

  public ReadableWord {
    frame = List.copyOf(frame);
  }
}
