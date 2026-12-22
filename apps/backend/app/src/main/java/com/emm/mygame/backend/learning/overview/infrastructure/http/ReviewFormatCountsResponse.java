package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.reviews.domain.DueCards;

record ReviewFormatCountsResponse(int recognition, int recall, int sentence) {

  static ReviewFormatCountsResponse of(DueCards due) {
    return new ReviewFormatCountsResponse(
        due.countOf(ReviewFormat.RECOGNITION),
        due.countOf(ReviewFormat.RECALL),
        due.countOf(ReviewFormat.SENTENCE));
  }
}
