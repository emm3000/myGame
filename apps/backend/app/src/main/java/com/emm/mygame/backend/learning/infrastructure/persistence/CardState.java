package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.memory.domain.StepPhase;

enum CardState {
  LEARNING,
  REVIEW,
  RELEARNING;

  static CardState of(StepPhase phase) {
    return switch (phase) {
      case LEARNING -> LEARNING;
      case RELEARNING -> RELEARNING;
    };
  }
}
