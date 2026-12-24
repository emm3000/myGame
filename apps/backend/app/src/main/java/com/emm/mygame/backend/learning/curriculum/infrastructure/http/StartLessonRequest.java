package com.emm.mygame.backend.learning.curriculum.infrastructure.http;

import jakarta.validation.constraints.NotEmpty;

record StartLessonRequest(@NotEmpty String lessonId) {

  @Override
  public String toString() {
    return "StartLessonRequest[lessonId=redacted]";
  }
}
