package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.retention.domain.NewlyRetainedLesson;
import java.time.Instant;
import java.util.Optional;

public class RatedReview {

  private final MemoryRating rating;
  private final MemoryCard card;
  private final Instant dueAt;
  private final int stableWordCount;
  private final int retainedWordCount;
  private final NewlyRetainedLesson retainedLesson;

  public RatedReview(
      MemoryRating rating,
      MemoryCard card,
      Instant dueAt,
      int stableWordCount,
      int retainedWordCount,
      NewlyRetainedLesson retainedLesson) {
    this.rating = rating;
    this.card = card;
    this.dueAt = dueAt;
    this.stableWordCount = stableWordCount;
    this.retainedWordCount = retainedWordCount;
    this.retainedLesson = retainedLesson;
  }

  public MemoryRating rating() {
    return rating;
  }

  public MemoryCard card() {
    return card;
  }

  public Instant dueAt() {
    return dueAt;
  }

  public int stableWordCount() {
    return stableWordCount;
  }

  public int retainedWordCount() {
    return retainedWordCount;
  }

  public Optional<NewlyRetainedLesson> retainedLesson() {
    return Optional.ofNullable(retainedLesson);
  }
}
