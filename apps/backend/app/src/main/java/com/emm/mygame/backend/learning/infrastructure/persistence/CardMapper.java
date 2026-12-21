package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

final class CardMapper {

  private CardMapper() {}

  static HeldCard toDomain(CardEntity entity) {
    return new HeldCard(entity.id().wordId(), memoryCardOf(entity.columns()));
  }

  static HeldCard toDomain(AggregatedCard aggregated) {
    return new HeldCard(aggregated.wordId(), memoryCardOf(aggregated.columns()));
  }

  private static MemoryCard memoryCardOf(CardColumns columns) {
    return columns.lastReviewAt() == null ? enteredCardOf(columns) : reviewedCardOf(columns);
  }

  private static EnteredCard enteredCardOf(CardColumns columns) {
    boolean isAsItEntered = columns.step() == 0 && !columns.isRetained();
    if (!isAsItEntered) {
      throw new IllegalStateException("A stored card with no review is not as it entered");
    }
    return new EnteredCard(columns.enteredAt().truncatedTo(ChronoUnit.MILLIS));
  }

  private static MemoryCard reviewedCardOf(CardColumns columns) {
    Instant enteredAt = columns.enteredAt().truncatedTo(ChronoUnit.MILLIS);
    boolean isRetained = columns.isRetained();
    RecalledMemory memory = memoryOf(columns);
    return switch (columns.state()) {
      case LEARNING ->
          new CardOnStep(enteredAt, StepPhase.LEARNING, columns.step(), memory, isRetained);
      case RELEARNING ->
          new CardOnStep(enteredAt, StepPhase.RELEARNING, columns.step(), memory, isRetained);
      case REVIEW -> new CardInReview(enteredAt, memory, isRetained);
    };
  }

  private static RecalledMemory memoryOf(CardColumns columns) {
    return new RecalledMemory(
        columns.stability(),
        columns.difficulty(),
        columns.lastReviewAt().truncatedTo(ChronoUnit.MILLIS),
        columns.lastRating());
  }
}
