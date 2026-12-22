package com.emm.mygame.backend.learning.memory.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public record CardSchedule(MemoryTerms terms) {

  public Instant computeDueInstant(MemoryCard card) {
    return switch (card) {
      case EnteredCard entered -> entered.enteredAt();
      case CardOnStep onStep -> onStep.memory().lastReviewAt().plus(stepDelayOf(onStep));
      case CardInReview inReview ->
          inReview.memory().lastReviewAt().plus(Duration.ofDays(intervalDaysOf(inReview)));
    };
  }

  private Duration stepDelayOf(CardOnStep card) {
    List<Integer> stepsSeconds = card.phase().stepsSeconds(terms);
    if (card.step() >= stepsSeconds.size()) {
      throw new IllegalArgumentException("the terms do not hold the card's step");
    }
    boolean isHardAtTheFirstStep =
        card.step() == 0 && card.memory().lastRating() == MemoryRating.HARD;
    return isHardAtTheFirstStep
        ? firstStepDelayAfterHard(stepsSeconds)
        : Duration.ofSeconds(stepsSeconds.get(card.step()));
  }

  private static Duration firstStepDelayAfterHard(List<Integer> stepsSeconds) {
    Duration first = Duration.ofSeconds(stepsSeconds.getFirst());
    return stepsSeconds.size() == 1
        ? first.multipliedBy(3).dividedBy(2)
        : first.plusSeconds(stepsSeconds.get(1)).dividedBy(2);
  }

  private long intervalDaysOf(CardInReview card) {
    double days =
        ForgettingCurve.of(terms).daysUntil(terms.desiredRetention(), card.memory().stability());
    return (long) Math.min(Math.max(Math.rint(days), 1), terms.maximumIntervalDays());
  }
}
