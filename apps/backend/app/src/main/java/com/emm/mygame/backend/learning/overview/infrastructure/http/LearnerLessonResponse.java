package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.overview.domain.LearnerLesson;
import java.util.List;

record LearnerLessonResponse(
    String id,
    String theme,
    String topic,
    boolean isStudied,
    boolean isRetained,
    List<LessonWordResponse> words,
    int enteringWordCount) {

  LearnerLessonResponse {
    words = List.copyOf(words);
  }

  static LearnerLessonResponse of(LearnerLesson learnerLesson) {
    return new LearnerLessonResponse(
        learnerLesson.lesson().id(),
        learnerLesson.lesson().theme(),
        nameTopic(learnerLesson.lesson().topic()),
        learnerLesson.isStudied(),
        learnerLesson.isRetained(),
        learnerLesson.words().stream().map(LessonWordResponse::of).toList(),
        learnerLesson.enteringWordCount());
  }

  private static String nameTopic(LessonTopic topic) {
    return switch (topic) {
      case DAY_TO_DAY -> "dayToDay";
      case WORK -> "work";
    };
  }
}
