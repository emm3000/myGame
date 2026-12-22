package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record ReviewCalendar(MemoryTerms memoryTerms) {

  private static final Comparator<DueCard> BY_DUE_INSTANT_THEN_WORD =
      Comparator.comparing(DueCard::dueAt).thenComparing(due -> due.held().wordId());

  public DueCards dueCardsAt(List<HeldCard> cards, Instant now) {
    return new DueCards(
        cards.stream()
            .map(held -> new DueCard(held, dueInstantOf(held)))
            .filter(card -> !card.dueAt().isAfter(now))
            .sorted(BY_DUE_INSTANT_THEN_WORD)
            .toList());
  }

  public Optional<Instant> nextDueAfter(List<HeldCard> cards, Instant readAt) {
    return cards.stream()
        .map(this::dueInstantOf)
        .filter(dueAt -> dueAt.isAfter(readAt))
        .min(Comparator.naturalOrder());
  }

  private Instant dueInstantOf(HeldCard held) {
    return new CardSchedule(memoryTerms).computeDueInstant(held.card());
  }
}
