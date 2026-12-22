package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;

public record StoredLearnerWords(Scaffold scaffold, List<CardWithReviews> cards) {

  public StoredLearnerWords {
    cards = List.copyOf(cards);
  }
}
