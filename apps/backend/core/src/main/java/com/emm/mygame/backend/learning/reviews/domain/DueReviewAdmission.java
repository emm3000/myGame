package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import java.time.Instant;
import java.util.List;

public class DueReviewAdmission {

  private final LessonCatalog lessons;
  private final CardRepository cards;
  private final MemoryTerms terms;

  public DueReviewAdmission(LessonCatalog lessons, CardRepository cards, MemoryTerms terms) {
    this.lessons = lessons;
    this.cards = cards;
    this.terms = terms;
  }

  public DueReview admit(PlayerId playerId, String wordId, Instant now) {
    TaughtWord taught = TaughtWord.of(wordId, lessons);
    List<HeldCard> learnerCards = cards.findCards(playerId);
    HeldCard held =
        learnerCards.stream()
            .filter(card -> card.wordId().equals(wordId))
            .findFirst()
            .orElseThrow(WordNotHeldException::new);
    Instant dueAt = new CardSchedule(terms).computeDueInstant(held.card());
    if (dueAt.isAfter(now)) {
      throw new ReviewNotDueException(dueAt);
    }
    return new DueReview(taught, held, learnerCards);
  }
}
