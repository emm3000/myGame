package com.emm.mygame.backend.learning.infrastructure.persistence;

import java.time.Instant;

record AggregatedCard(
    String wordId,
    String state,
    Integer step,
    Double stability,
    Double difficulty,
    Instant lastReviewAt,
    String lastRating,
    Instant enteredAt,
    Instant retainedAt) {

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
