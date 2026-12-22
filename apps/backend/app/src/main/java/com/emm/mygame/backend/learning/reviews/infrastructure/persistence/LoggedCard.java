package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.annotations.ColumnTransformer;

@Embeddable
class LoggedCard {

  @ColumnTransformer(write = "?::memory_state")
  private String state;

  private Integer step;
  private Double stability;
  private Double difficulty;
  private Instant lastReviewAt;

  @ColumnTransformer(write = "?::memory_rating")
  private String lastRating;

  private Instant enteredAt;
  private Instant retainedAt;

  protected LoggedCard() {}

  LoggedCard(MemoryCard card) {
    enteredAt = card.enteredAt().truncatedTo(ChronoUnit.MILLIS);
    card.retainedAt().ifPresent(at -> retainedAt = at.truncatedTo(ChronoUnit.MILLIS));
    switch (card) {
      case EnteredCard _ -> {
        state = "learning";
        step = 0;
      }
      case CardOnStep onStep -> {
        state = EnumLabel.of(onStep.phase());
        step = onStep.step();
        remember(onStep.memory());
      }
      case CardInReview inReview -> {
        state = "review";
        remember(inReview.memory());
      }
    }
  }

  private void remember(RecalledMemory memory) {
    stability = memory.stability();
    difficulty = memory.difficulty();
    lastReviewAt = memory.lastReviewAt().truncatedTo(ChronoUnit.MILLIS);
    lastRating = EnumLabel.of(memory.lastRating());
  }
}
