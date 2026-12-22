package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Optional;

@Entity
@Table(name = "pending_reviews")
class PendingReviewEntity {

  @EmbeddedId private PendingReviewId id;
  private boolean hintShown;
  private String shownFrame;
  private String nearMissAnswer;
  private String typedSentence;

  protected PendingReviewEntity() {}

  PendingReviewId id() {
    return id;
  }

  boolean isHintShown() {
    return hintShown;
  }

  Optional<String> shownFrame() {
    return Optional.ofNullable(shownFrame);
  }

  Optional<String> nearMissAnswer() {
    return Optional.ofNullable(nearMissAnswer);
  }

  Optional<String> typedSentence() {
    return Optional.ofNullable(typedSentence);
  }
}
