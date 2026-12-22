package com.emm.mygame.backend.learning.domain;

import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;

public enum ReviewFormat {
  RECOGNITION,
  RECALL,
  SENTENCE;

  public static ReviewFormat of(MemoryCard card) {
    return switch (card) {
      case EnteredCard _ -> RECOGNITION;
      case CardOnStep onStep -> onStep.phase() == StepPhase.LEARNING ? RECOGNITION : RECALL;
      case CardInReview inReview -> inReview.memory().isStable() ? SENTENCE : RECALL;
    };
  }
}
