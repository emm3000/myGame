package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import com.emm.mygame.backend.account.domain.PlayerId;

public record SubmitReviewAnswerCommand(PlayerId playerId, String wordId, String answer) {

  @Override
  public String toString() {
    return "SubmitReviewAnswerCommand[playerId=%s, wordId=%s, answer=redacted]"
        .formatted(playerId, wordId);
  }
}
