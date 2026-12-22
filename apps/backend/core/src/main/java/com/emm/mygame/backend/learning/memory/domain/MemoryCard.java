package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;
import java.util.Optional;

public sealed interface MemoryCard permits EnteredCard, CardOnStep, CardInReview {

  Instant enteredAt();

  Optional<Instant> retainedAt();

  Instant keyInstant();
}
