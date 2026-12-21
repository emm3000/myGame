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
    MemoryCard card =
        entity.lastReviewAt() == null ? enteredCardOf(entity) : reviewedCardOf(entity);
    return new HeldCard(entity.id().wordId(), card);
  }

  private static EnteredCard enteredCardOf(CardEntity entity) {
    boolean isAsItEntered =
        entity.state() == CardState.LEARNING && entity.step() == 0 && entity.retainedAt() == null;
    if (!isAsItEntered) {
      throw new IllegalStateException("A stored card with no review is not as it entered");
    }
    return new EnteredCard(entity.enteredAt().truncatedTo(ChronoUnit.MILLIS));
  }

  private static MemoryCard reviewedCardOf(CardEntity entity) {
    Instant enteredAt = entity.enteredAt().truncatedTo(ChronoUnit.MILLIS);
    boolean isRetained = entity.retainedAt() != null;
    RecalledMemory memory = memoryOf(entity);
    return switch (entity.state()) {
      case LEARNING ->
          new CardOnStep(enteredAt, StepPhase.LEARNING, entity.step(), memory, isRetained);
      case RELEARNING ->
          new CardOnStep(enteredAt, StepPhase.RELEARNING, entity.step(), memory, isRetained);
      case REVIEW -> new CardInReview(enteredAt, memory, isRetained);
    };
  }

  private static RecalledMemory memoryOf(CardEntity entity) {
    return new RecalledMemory(
        entity.stability(),
        entity.difficulty(),
        entity.lastReviewAt().truncatedTo(ChronoUnit.MILLIS),
        entity.lastRating());
  }
}
