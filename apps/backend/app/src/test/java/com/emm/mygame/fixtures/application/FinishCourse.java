package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;

@Service
public class FinishCourse {

  private final LessonReviews lessonReviews;

  public FinishCourse(LessonReviews lessonReviews) {
    this.lessonReviews = lessonReviews;
  }

  public void execute(String command) {
    lessonReviews.answer(command);
  }
}
