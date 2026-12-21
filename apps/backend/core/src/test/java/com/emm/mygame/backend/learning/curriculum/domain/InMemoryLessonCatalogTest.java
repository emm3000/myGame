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
    lessons.addLesson(lessonOf("lesson-5", "word-63"));
    lessons.listHeadword("school");
    return lessons;
  }

  private static Lesson lessonOf(String id, String... wordIds) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        Stream.of(wordIds).map(InMemoryLessonCatalogTest::wordOf).toList());
  }

  private static LessonWord wordOf(String id) {
    return new LessonWord(
        id,
        List.of("home"),
        "hogar",
        "the place where you live",
        new WordFrame("This is my home.", "This is my ____."),
        List.of());
  }
}
