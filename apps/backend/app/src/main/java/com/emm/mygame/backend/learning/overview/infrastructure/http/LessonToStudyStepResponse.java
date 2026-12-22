package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.guidance.domain.LessonToStudy;

record LessonToStudyStepResponse(String kind, String lessonId, TextTitleResponse text)
    implements NextStepResponse {

  static LessonToStudyStepResponse of(LessonToStudy study) {
    return new LessonToStudyStepResponse(
        "lessonToStudy",
        study.lessonId(),
        study.newestText().map(TextTitleResponse::of).orElse(null));
  }
}
