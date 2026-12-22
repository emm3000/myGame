package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardReview;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class ReviewedCard {

  private ReviewedCard() {}

  static CardWithReviews atEachDue(String wordId, Instant enteredAt, MemoryRating... ratings) {
    MemoryCard card = new EnteredCard(enteredAt);
    List<LoggedRating> reviews = new ArrayList<>();
    for (MemoryRating rating : ratings) {
      Instant dueAt = new CardSchedule(MemoryTerms.DEFAULT).computeDueInstant(card);
      card = new CardReview(MemoryTerms.DEFAULT).reviewed(card, rating, dueAt);
      reviews.addFirst(new LoggedRating(rating, dueAt));
    }
    return new CardWithReviews(new HeldCard(wordId, card), reviews);
  }
}
