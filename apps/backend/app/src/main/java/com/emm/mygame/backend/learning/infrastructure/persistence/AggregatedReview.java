package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.words.domain.LoggedRating;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

record AggregatedReview(String wordId, String rating, Instant reviewedAt) {

  LoggedRating toDomain() {
    return new LoggedRating(
        new MemoryRatingConverter().convertToEntityAttribute(rating),
        reviewedAt.truncatedTo(ChronoUnit.MILLIS));
  }
}
