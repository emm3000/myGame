package com.emm.mygame.backend.learning.reviews.application.serveduereviews;

import com.emm.mygame.backend.learning.prompts.domain.PromptedReview;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class DueReviews {

  private final List<PromptedReview> due;
  private final List<String> readFirstLessonIds;
  private final Instant nextDueAt;
  private final Instant readAt;

  DueReviews(
      List<PromptedReview> due,
      List<String> readFirstLessonIds,
      Instant nextDueAt,
      Instant readAt) {
    this.due = List.copyOf(due);
    this.readFirstLessonIds = List.copyOf(readFirstLessonIds);
    this.nextDueAt = nextDueAt;
    this.readAt = readAt;
  }

  public List<PromptedReview> due() {
    return due;
  }

  public List<String> readFirstLessonIds() {
    return readFirstLessonIds;
  }

  public Optional<Instant> nextDueAt() {
    return Optional.ofNullable(nextDueAt);
  }

  public Instant readAt() {
    return readAt;
  }
}
