package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import java.util.List;

public record CardWithReviews(HeldCard held, List<LoggedRating> latestReviews) {

  public CardWithReviews {
    latestReviews = List.copyOf(latestReviews);
  }
}
