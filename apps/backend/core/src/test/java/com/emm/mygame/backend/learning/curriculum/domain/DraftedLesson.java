package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.stream.Stream;

final class DraftedLesson {

  private DraftedLesson() {}

  static Lesson of(String id, String... lemmas) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        Stream.of(lemmas).map(lemma -> wordOf(id, lemma)).toList());
  }

  private static LessonWord wordOf(String lessonId, String lemma) {
    return new LessonWord(
        lessonId + "-" + lemma,
        List.of(lemma),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
