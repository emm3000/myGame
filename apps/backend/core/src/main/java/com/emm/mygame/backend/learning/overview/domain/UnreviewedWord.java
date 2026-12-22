package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import java.util.List;

public record UnreviewedWord(
    String wordId,
    String word,
    WordStanding standing,
    WordSupport support,
    List<FrameSpan> readingFrame)
    implements LearnerWord {

  public UnreviewedWord {
    readingFrame = List.copyOf(readingFrame);
  }
}
