package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.stream.Stream;

class InMemoryLessonCatalogTest extends LessonCatalogContractTest {

  @Override
  protected LessonCatalog recordedLessons() {
    InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
    lessons.addLesson(lessonOf("lesson-1", "lesson-1-1"));
    lessons.addLesson(lessonOf("lesson-2", "lesson-2-1"));
    lessons.addLesson(lessonOf("lesson-3", "word-38", "word-32"));
    lessons.addLesson(lessonOf("lesson-4", "word-62"));
    lessons.addLesson(lessonOf("lesson-5", wordOf("word-63", "laptop")));
    lessons.listHeadword("school");
    return lessons;
  }

  private static Lesson lessonOf(String id, String... wordIds) {
    return lessonOf(
        id, Stream.of(wordIds).map(wordId -> wordOf(wordId, "home")).toArray(LessonWord[]::new));
  }

  private static Lesson lessonOf(String id, LessonWord... words) {
    return new Lesson(id, "At home", LessonTopic.DAY_TO_DAY, List.of(words));
  }

  private static LessonWord wordOf(String id, String lemma) {
    return new LessonWord(
        id,
        List.of(lemma),
        "hogar",
        "the place where you live",
        new WordFrame("This is my " + lemma + ".", "This is my ____."),
        List.of());
  }
}
