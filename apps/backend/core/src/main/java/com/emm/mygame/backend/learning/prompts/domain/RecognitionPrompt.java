package com.emm.mygame.backend.learning.prompts.domain;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import java.util.List;

public record RecognitionPrompt(String word, List<FrameSpan> frame, List<OfferedMeaning> choices)
    implements ReviewPrompt {

  public RecognitionPrompt {
    frame = List.copyOf(frame);
    choices = List.copyOf(choices);
  }
}
