package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;

@Service
public class FinishLesson {

  private final AnswerReview answerReview;

  public FinishLesson(AnswerReview answerReview) {
    this.answerReview = answerReview;
  }

  public String execute(String command) {
    return answerReview.execute(command);
  }
}
