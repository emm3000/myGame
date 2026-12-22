package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.guidance.domain.ReviewsDue;
import java.util.List;

record ReviewsStepResponse(
    String kind,
    int count,
    ReviewFormatCountsResponse formats,
    List<String> readFirst,
    String lessonId)
    implements NextStepResponse {

  ReviewsStepResponse {
    readFirst = List.copyOf(readFirst);
  }

  static ReviewsStepResponse of(ReviewsDue reviews) {
    return new ReviewsStepResponse(
        "reviews",
        reviews.dueCards().count(),
        ReviewFormatCountsResponse.of(reviews.dueCards()),
        reviews.readFirstLessonIds(),
        reviews.lessonIdToStudy().orElse(null));
  }
}
