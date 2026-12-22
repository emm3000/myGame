package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import java.util.List;

public record CardWithReviews(HeldCard held, List<LoggedRating> latestReviews) {

  public CardWithReviews {
    latestReviews = List.copyOf(latestReviews);
  }

  List<LoggedRating> misses() {
    return latestReviews.stream().filter(review -> review.rating() == MemoryRating.AGAIN).toList();
  }
}
