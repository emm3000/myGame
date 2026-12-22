package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;

record CardRetention(MemoryCard card) {

  WordStanding standing() {
    if (isRetained()) {
      return WordStanding.RETAINED;
    }
    if (isLearning()) {
      return WordStanding.RECOGNIZE;
    }
    return isStable() ? WordStanding.HOLD : WordStanding.RECALL;
  }

  boolean isRetained() {
    return card.retainedAt().isPresent() && isStable();
  }

  boolean isStable() {
    return switch (card) {
      case EnteredCard _ -> false;
      case CardOnStep onStep -> onStep.memory().isStable();
      case CardInReview inReview -> inReview.memory().isStable();
    };
  }

  private boolean isLearning() {
    return switch (card) {
      case EnteredCard _ -> true;
      case CardOnStep onStep -> onStep.phase() == StepPhase.LEARNING;
      case CardInReview _ -> false;
    };
  }
}
