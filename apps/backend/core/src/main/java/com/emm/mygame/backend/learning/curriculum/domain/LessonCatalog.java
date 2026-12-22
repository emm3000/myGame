package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.Optional;

public interface LessonCatalog {

  List<Lesson> lessons();

  Optional<Lesson> findLesson(String lessonId);

  Optional<Lesson> findLessonOfWord(String wordId);

  boolean isHeadword(String word);
}
