package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.serveduereviews.DueReviews;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import java.util.List;

record ServeDueReviewsResponse(
    List<DueReviewResponse> due, List<String> readFirst, String nextDueAt, String readAt) {

  ServeDueReviewsResponse {
    due = List.copyOf(due);
    readFirst = List.copyOf(readFirst);
  }

  static ServeDueReviewsResponse from(DueReviews reviews) {
    return new ServeDueReviewsResponse(
        reviews.due().stream().map(DueReviewResponse::from).toList(),
        reviews.readFirstLessonIds(),
        reviews.nextDueAt().map(WireInstant::toText).orElse(null),
        WireInstant.toText(reviews.readAt()));
  }

  @Override
  public String toString() {
    return "ServeDueReviewsResponse[due=redacted, readFirst=redacted, nextDueAt=%s, readAt=%s]"
        .formatted(nextDueAt, readAt);
  }
}
