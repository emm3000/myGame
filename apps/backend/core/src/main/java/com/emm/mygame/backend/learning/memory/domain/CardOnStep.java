package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;
import java.util.Optional;

public record CardOnStep(
    Instant enteredAt, StepPhase phase, int step, RecalledMemory memory, boolean isRetained)
    implements MemoryCard {

  public CardOnStep {
    if (step < 0) {
      throw new IllegalArgumentException("a step is 0 or more");
    }
    if (phase == StepPhase.LEARNING && isRetained) {
      throw new IllegalArgumentException("a card in learning is never retained");
    }
  }

  @Override
  public Instant keyInstant() {
    return memory.lastReviewAt();
  }

  @Override
  public Optional<Instant> retainedAt() {
    return isRetained ? Optional.of(memory.lastReviewAt()) : Optional.empty();
  }

  CardOnStep movedTo(int nextStep) {
    return new CardOnStep(enteredAt, phase, nextStep, memory, isRetained);
  }

  CardInReview pastItsSteps() {
    return new CardInReview(enteredAt, memory, isRetained);
  }
}
