package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.retention.domain.NewlyRetainedLesson;
import java.util.List;

record RetainedLessonResponse(String lessonId, List<String> words) {

  RetainedLessonResponse {
    words = List.copyOf(words);
  }

  static RetainedLessonResponse of(NewlyRetainedLesson retained) {
    return new RetainedLessonResponse(retained.lessonId(), retained.words());
  }
}
