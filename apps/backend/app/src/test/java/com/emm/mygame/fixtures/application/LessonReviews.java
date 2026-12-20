package com.emm.mygame.fixtures.application;

public class LessonReviews {

  private final AnswerReview answerReview;

  public LessonReviews(AnswerReview answerReview) {
    this.answerReview = answerReview;
  }

  public AnsweredReview answer(String rating) {
    return answerReview.execute(new AnswerReviewCommand(rating));
  }
}
