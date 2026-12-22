package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import com.emm.mygame.backend.learning.reviews.domain.ReviewLog;
import com.emm.mygame.backend.learning.reviews.domain.ReviewLogEntry;
import org.springframework.stereotype.Repository;

@Repository
class ReviewLogAdapter implements ReviewLog {

  private final ReviewLogEntryJpaRepository entries;

  ReviewLogAdapter(ReviewLogEntryJpaRepository entries) {
    this.entries = entries;
  }

  @Override
  public void append(ReviewLogEntry entry) {
    entries.save(new ReviewLogEntryEntity(entry));
  }
}
