package com.emm.mygame.fixtures.infrastructure;

import com.emm.mygame.fixtures.application.AnswerReview;
import com.emm.mygame.fixtures.application.AnswerReviewCommand;
import com.emm.mygame.fixtures.application.AnsweredReview;

public class AnswerReviewController {

  private final AnswerReview answerReview;

  public AnswerReviewController(AnswerReview answerReview) {
    this.answerReview = answerReview;
  }

  public AnsweredReview answer(String rating) {
    return answerReview.execute(new AnswerReviewCommand(rating));
  }
}
