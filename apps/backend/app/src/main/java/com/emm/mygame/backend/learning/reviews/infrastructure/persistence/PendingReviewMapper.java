package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import com.emm.mygame.backend.learning.reviews.domain.PendingReview;

final class PendingReviewMapper {

  private PendingReviewMapper() {}

  static PendingReview toDomain(PendingReviewEntity entity) {
    return new PendingReview(
        entity.isHintShown(),
        entity.shownFrame().orElse(null),
        entity.nearMissAnswer().orElse(null),
        entity.typedSentence().orElse(null));
  }
}
