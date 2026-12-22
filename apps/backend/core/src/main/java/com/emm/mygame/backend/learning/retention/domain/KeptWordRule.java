package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record KeptWordRule(MemoryTerms memoryTerms, int keptSecondsBeforeDue) {

  public Set<String> chooseKeptWordIds(List<HeldCard> cards, Instant now) {
    return cards.stream()
        .filter(held -> isKept(held.card(), now))
        .map(HeldCard::wordId)
        .collect(Collectors.toUnmodifiableSet());
  }

  private boolean isKept(MemoryCard card, Instant now) {
    return switch (card) {
      case EnteredCard _ -> false;
      case CardOnStep onStep -> isKept(onStep.memory(), timeToDueOf(onStep, now));
      case CardInReview inReview -> isKept(inReview.memory(), timeToDueOf(inReview, now));
    };
  }

  private Duration timeToDueOf(MemoryCard card, Instant now) {
    return Duration.between(now, new CardSchedule(memoryTerms).computeDueInstant(card));
  }

  private boolean isKept(RecalledMemory memory, Duration timeToDue) {
    boolean isNearReview = timeToDue.compareTo(Duration.ofSeconds(keptSecondsBeforeDue)) < 0;
    boolean isMissedAndWaiting =
        memory.lastRating() == MemoryRating.AGAIN && timeToDue.isPositive();
    return isNearReview && !isMissedAndWaiting;
  }
}
