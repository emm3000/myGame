package com.emm.mygame.backend.learning.memory.domain;

import java.util.List;

public enum StepPhase {
  LEARNING,
  RELEARNING;

  List<Integer> stepsSeconds(MemoryTerms terms) {
    return switch (this) {
      case LEARNING -> terms.learningStepsSeconds();
      case RELEARNING -> terms.relearningStepsSeconds();
    };
  }
}
