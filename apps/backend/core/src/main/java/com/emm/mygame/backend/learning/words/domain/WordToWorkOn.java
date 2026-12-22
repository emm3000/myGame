package com.emm.mygame.backend.learning.words.domain;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record WordToWorkOn(String wordId, int missed, int reviewed, Instant latestMissAt) {

  static final Comparator<WordToWorkOn> MOST_MISSED_FIRST =
      Comparator.comparing(WordToWorkOn::missed, Comparator.reverseOrder())
          .thenComparing(WordToWorkOn::latestMissAt, Comparator.reverseOrder())
          .thenComparing(WordToWorkOn::wordId);

  static WordToWorkOn from(CardWithReviews card) {
    List<LoggedRating> misses = card.misses();
    Instant latestMissAt =
        misses.stream()
            .map(LoggedRating::reviewedAt)
            .max(Comparator.naturalOrder())
            .orElseThrow(() -> new IllegalArgumentException("a word to work on was missed"));
    return new WordToWorkOn(
        card.held().wordId(), misses.size(), card.latestReviews().size(), latestMissAt);
  }
}
