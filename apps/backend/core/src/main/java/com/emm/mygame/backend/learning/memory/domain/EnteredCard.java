package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;
import java.util.Optional;

public record EnteredCard(Instant enteredAt) implements MemoryCard {

  @Override
  public Optional<Instant> retainedAt() {
    return Optional.empty();
  }
}
