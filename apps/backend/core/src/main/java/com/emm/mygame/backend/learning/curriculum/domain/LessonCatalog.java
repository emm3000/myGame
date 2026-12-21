package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.Optional;

public interface LessonCatalog {

  List<Lesson> lessons();

  Optional<Lesson> lessonOf(String lessonId);

  Optional<Lesson> lessonOfWord(String wordId);

  boolean isHeadword(String word);
}
