package com.emm.mygame.backend.learning.infrastructure.persistence;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

record AggregatedCard(
    String wordId,
    String state,
    @Nullable Integer step,
    @Nullable Double stability,
    @Nullable Double difficulty,
    @Nullable Instant lastReviewAt,
    @Nullable String lastRating,
    Instant enteredAt,
    @Nullable Instant retainedAt) {

  CardColumns columns() {
    return new CardColumns(
        new CardStateConverter().convertToEntityAttribute(state),
        step,
        stability,
        difficulty,
        lastReviewAt,
        new MemoryRatingConverter().convertToEntityAttribute(lastRating),
        enteredAt,
        retainedAt != null);
  }
}
