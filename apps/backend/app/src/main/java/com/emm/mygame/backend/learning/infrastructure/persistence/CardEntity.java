package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import jakarta.persistence.Convert;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "cards")
class CardEntity {

  @EmbeddedId private CardId id;

  @Convert(converter = CardStateConverter.class)
  private CardState state;

  private Integer step;
  private Double stability;
  private Double difficulty;
  private Instant lastReviewAt;

  @Convert(converter = MemoryRatingConverter.class)
  private MemoryRating lastRating;

  private Instant enteredAt;
  private Instant retainedAt;

  protected CardEntity() {}

  CardId id() {
    return id;
  }

  CardColumns columns() {
    return new CardColumns(
        state,
        step,
        stability,
        difficulty,
        lastReviewAt,
        lastRating,
        enteredAt,
        retainedAt != null);
  }
}
