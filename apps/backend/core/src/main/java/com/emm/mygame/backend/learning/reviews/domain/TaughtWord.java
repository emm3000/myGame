package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import java.util.Optional;

public record TaughtWord(Lesson lesson, LessonWord word) {

  public static TaughtWord of(String wordId, LessonCatalog lessons) {
    return lessons
        .findLessonOfWord(wordId)
        .flatMap(lesson -> taughtIn(lesson, wordId))
        .orElseThrow(UnknownWordException::new);
  }

  private static Optional<TaughtWord> taughtIn(Lesson lesson, String wordId) {
    return lesson.words().stream()
        .filter(word -> word.id().equals(wordId))
        .findFirst()
        .map(word -> new TaughtWord(lesson, word));
  }
}
