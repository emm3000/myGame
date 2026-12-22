package com.emm.mygame.backend.learning.prompts.domain;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import java.util.List;

public record RecallPrompt(String meaning, List<FrameSpan> gappedFrame) implements ReviewPrompt {

  public RecallPrompt {
    gappedFrame = List.copyOf(gappedFrame);
  }
}
