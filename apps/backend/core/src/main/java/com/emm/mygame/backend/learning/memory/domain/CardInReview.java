package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;
import java.util.Optional;

public record CardInReview(Instant enteredAt, RecalledMemory memory, boolean isRetained)
    implements MemoryCard {

  @Override
  public Instant keyInstant() {
    return memory.lastReviewAt();
  }

  @Override
  public Optional<Instant> retainedAt() {
    return isRetained ? Optional.of(memory.lastReviewAt()) : Optional.empty();
  }
}
