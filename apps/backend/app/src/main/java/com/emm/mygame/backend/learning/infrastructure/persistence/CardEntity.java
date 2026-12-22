package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import jakarta.persistence.Convert;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "cards")
class CardEntity {

  @EmbeddedId private CardId id;

  @Convert(converter = CardStateConverter.class)
  private CardState state;

  private @Nullable Integer step;
  private @Nullable Double stability;
  private @Nullable Double difficulty;
  private @Nullable Instant lastReviewAt;

  @Convert(converter = MemoryRatingConverter.class)
  private @Nullable MemoryRating lastRating;

  private Instant enteredAt;
  private @Nullable Instant retainedAt;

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
