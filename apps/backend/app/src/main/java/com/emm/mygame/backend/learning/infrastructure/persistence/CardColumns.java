package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.jspecify.annotations.Nullable;

record CardColumns(
    CardState state,
    @Nullable Integer step,
    @Nullable Double stability,
    @Nullable Double difficulty,
    @Nullable Instant lastReviewAt,
    @Nullable MemoryRating lastRating,
    Instant enteredAt,
    boolean isRetained) {

  static CardColumns of(MemoryCard card) {
    return switch (card) {
      case EnteredCard entered ->
          new CardColumns(
              CardState.LEARNING, 0, null, null, null, null, cut(entered.enteredAt()), false);
      case CardOnStep onStep ->
          reviewed(onStep, CardState.of(onStep.phase()), onStep.step(), onStep.memory());
      case CardInReview inReview -> reviewed(inReview, CardState.REVIEW, null, inReview.memory());
    };
  }

  private static CardColumns reviewed(
      MemoryCard card, CardState state, @Nullable Integer step, RecalledMemory memory) {
    return new CardColumns(
        state,
        step,
        memory.stability(),
        memory.difficulty(),
        cut(memory.lastReviewAt()),
        memory.lastRating(),
        cut(card.enteredAt()),
        card.retainedAt().isPresent());
  }

  private static Instant cut(Instant instant) {
    return instant.truncatedTo(ChronoUnit.MILLIS);
  }

  String stateLabel() {
    return new CardStateConverter().convertToDatabaseColumn(state);
  }

  @Nullable String lastRatingLabel() {
    return new MemoryRatingConverter().convertToDatabaseColumn(lastRating);
  }
}
