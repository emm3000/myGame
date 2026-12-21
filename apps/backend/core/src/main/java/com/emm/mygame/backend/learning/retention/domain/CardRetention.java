package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;

record CardRetention(MemoryCard card) {

  private static final double STABLE_FROM_DAYS = 7;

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
      case CardOnStep onStep -> isStable(onStep.memory());
      case CardInReview inReview -> isStable(inReview.memory());
    };
  }

  private boolean isLearning() {
    return switch (card) {
      case EnteredCard _ -> true;
      case CardOnStep onStep -> onStep.phase() == StepPhase.LEARNING;
      case CardInReview _ -> false;
    };
  }

  private static boolean isStable(RecalledMemory memory) {
    return memory.stability() >= STABLE_FROM_DAYS;
  }
}
