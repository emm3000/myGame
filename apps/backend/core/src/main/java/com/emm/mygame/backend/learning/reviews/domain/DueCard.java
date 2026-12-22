package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import java.time.Instant;

public record DueCard(HeldCard held, Instant dueAt) {

  boolean isUnreviewed() {
    return held.card() instanceof EnteredCard;
  }

  ReviewFormat format() {
    return ReviewFormat.of(held.card());
  }
}
