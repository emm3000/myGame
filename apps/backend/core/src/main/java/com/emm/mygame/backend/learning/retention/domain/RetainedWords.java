package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record RetainedWords(int count, int total) {

  public static Optional<RetainedWords> countInFirstUnretainedLesson(
      List<Lesson> curriculum, Set<String> retainedLessonIds, List<HeldCard> cards) {
    return curriculum.stream()
        .filter(lesson -> !retainedLessonIds.contains(lesson.id()))
        .findFirst()
        .flatMap(lesson -> countInLesson(lesson, cards));
  }

  private static Optional<RetainedWords> countInLesson(Lesson lesson, List<HeldCard> cards) {
    Set<String> lessonWordIds =
        lesson.words().stream().map(LessonWord::id).collect(Collectors.toUnmodifiableSet());
    List<CardRetention> held =
        cards.stream()
            .filter(card -> lessonWordIds.contains(card.wordId()))
            .map(card -> new CardRetention(card.card()))
            .toList();
    if (held.isEmpty()) {
      return Optional.empty();
    }
    long retained = held.stream().filter(CardRetention::isRetained).count();
    return Optional.of(new RetainedWords((int) retained, held.size()));
  }
}
