package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import java.util.List;

public record DueReview(TaughtWord taught, HeldCard held, List<HeldCard> learnerCards) {

  public DueReview {
    learnerCards = List.copyOf(learnerCards);
  }

  List<HeldCard> learnerCardsWith(MemoryCard reviewed) {
    return learnerCards.stream()
        .map(card ->
            card.wordId().equals(held.wordId()) ? new HeldCard(held.wordId(), reviewed) : card)
        .toList();
  }
}
