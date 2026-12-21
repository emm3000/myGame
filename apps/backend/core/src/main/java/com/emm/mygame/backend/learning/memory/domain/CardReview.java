package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

public record CardReview(MemoryTerms terms) {

  private static final long RETAINED_AFTER_DAYS = 7;

  public MemoryCard reviewed(MemoryCard card, MemoryRating rating, Instant at) {
    return switch (card) {
      case EnteredCard entered -> alongSteps(firstReviewOf(entered, rating, at));
      case CardOnStep onStep -> alongSteps(recalledOnStep(onStep, rating, at));
      case CardInReview inReview -> afterReview(recalledInReview(inReview, rating, at));
    };
  }

  private CardOnStep firstReviewOf(EnteredCard card, MemoryRating rating, Instant at) {
    RecalledMemory memory = new MemoryModel(terms).firstMemoryOf(rating, at);
    return new CardOnStep(card.enteredAt(), StepPhase.LEARNING, 0, memory, false);
  }

  private CardOnStep recalledOnStep(CardOnStep card, MemoryRating rating, Instant at) {
    boolean isRetained =
        card.phase() == StepPhase.RELEARNING && isRetainedBy(rating, at, card.memory());
    return new CardOnStep(
        card.enteredAt(),
        card.phase(),
        card.step(),
        nextMemoryOf(card.memory(), rating, at),
        isRetained);
  }

  private CardInReview recalledInReview(CardInReview card, MemoryRating rating, Instant at) {
    return new CardInReview(
        card.enteredAt(),
        nextMemoryOf(card.memory(), rating, at),
        isRetainedBy(rating, at, card.memory()));
  }

  private static boolean isRetainedBy(MemoryRating rating, Instant at, RecalledMemory memory) {
    return rating == MemoryRating.GOOD
        && WholeDays.between(memory.lastReviewAt(), at) >= RETAINED_AFTER_DAYS;
  }

  private RecalledMemory nextMemoryOf(RecalledMemory memory, MemoryRating rating, Instant at) {
    if (at.isBefore(memory.lastReviewAt())) {
      throw new IllegalArgumentException("a review comes before the card's last one");
    }
    return new MemoryModel(terms).nextMemoryOf(memory, rating, at);
  }

  private MemoryCard alongSteps(CardOnStep card) {
    MemoryRating rating = card.memory().lastRating();
    int stepCount = card.phase().stepsSeconds(terms).size();
    boolean isPastSteps =
        stepCount == 0 || (card.step() >= stepCount && rating != MemoryRating.AGAIN);
    if (isPastSteps) {
      return card.pastItsSteps();
    }
    return switch (rating) {
      case AGAIN -> card.movedTo(0);
      case HARD -> card;
      case GOOD ->
          card.step() + 1 == stepCount ? card.pastItsSteps() : card.movedTo(card.step() + 1);
      case EASY -> card.pastItsSteps();
    };
  }

  private MemoryCard afterReview(CardInReview card) {
    boolean isForgotten = card.memory().lastRating() == MemoryRating.AGAIN;
    boolean isRelearned = isForgotten && !terms.relearningStepsSeconds().isEmpty();
    return isRelearned
        ? new CardOnStep(card.enteredAt(), StepPhase.RELEARNING, 0, card.memory(), false)
        : card;
  }
}
