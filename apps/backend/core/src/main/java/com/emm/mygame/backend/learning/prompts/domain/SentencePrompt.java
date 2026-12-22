package com.emm.mygame.backend.learning.prompts.domain;

import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import java.util.List;
import java.util.Optional;

public final class SentencePrompt implements ReviewPrompt {

  private final String meaning;
  private final List<FrameSpan> gappedFrame;
  private final WordComparison comparison;

  public SentencePrompt(String meaning, List<FrameSpan> gappedFrame, WordComparison comparison) {
    this.meaning = meaning;
    this.gappedFrame = List.copyOf(gappedFrame);
    this.comparison = comparison;
  }

  public String meaning() {
    return meaning;
  }

  public List<FrameSpan> gappedFrame() {
    return gappedFrame;
  }

  public Optional<WordComparison> comparison() {
    return Optional.ofNullable(comparison);
  }
}
