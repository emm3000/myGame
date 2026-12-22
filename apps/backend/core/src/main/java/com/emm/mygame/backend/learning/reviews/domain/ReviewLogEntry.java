package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.WholeDays;
import java.time.Instant;
import java.util.OptionalLong;

public record ReviewLogEntry(
    PlayerId playerId,
    String wordId,
    Instant reviewedAt,
    LoggedAnswer answer,
    MemoryRating rating,
    MemoryCard before,
    MemoryCard after) {

  public ReviewLogEntry {
    if (after instanceof EnteredCard) {
      throw new IllegalArgumentException("the card after a review was reviewed");
    }
    boolean isGradeOfAnotherFormat =
        answer.sentenceGrade().isPresent() && ReviewFormat.of(before) != ReviewFormat.SENTENCE;
    if (isGradeOfAnotherFormat) {
      throw new IllegalArgumentException("only a sentence has a sentence grade");
    }
  }

  public ReviewFormat format() {
    return ReviewFormat.of(before);
  }

  public OptionalLong elapsedDays() {
    return switch (before) {
      case EnteredCard _ -> OptionalLong.empty();
      case CardOnStep onStep -> daysSince(onStep.memory());
      case CardInReview inReview -> daysSince(inReview.memory());
    };
  }

  private OptionalLong daysSince(RecalledMemory memory) {
    return OptionalLong.of(WholeDays.between(memory.lastReviewAt(), reviewedAt));
  }
}
