package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public class InMemoryLessonCatalog implements LessonCatalog {

  private final List<Lesson> lessons = new ArrayList<>();
  private final Set<String> headwords = new HashSet<>();

  public void addLesson(Lesson lesson) {
    lessons.add(lesson);
  }

  public void listHeadword(String headword) {
    headwords.add(headword);
  }

  @Override
  public List<Lesson> lessons() {
    return List.copyOf(lessons);
  }

  @Override
  public Optional<Lesson> findLesson(String lessonId) {
    return lessons.stream().filter(lesson -> lesson.id().equals(lessonId)).findFirst();
  }

  @Override
  public Optional<Lesson> findLessonOfWord(String wordId) {
    return lessons.stream()
        .filter(lesson -> lesson.words().stream().anyMatch(word -> word.id().equals(wordId)))
        .findFirst();
  }

  @Override
  public boolean isHeadword(String word) {
    return headwords.contains(word.toLowerCase(Locale.ROOT));
  }
}
