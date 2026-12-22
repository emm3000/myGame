package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record DueCards(List<DueCard> inDueOrder) {

  public DueCards {
    inDueOrder = List.copyOf(inDueOrder);
  }

  public boolean isEmpty() {
    return inDueOrder.isEmpty();
  }

  public int count() {
    return inDueOrder.size();
  }

  public int countOf(ReviewFormat format) {
    return Math.toIntExact(inDueOrder.stream().filter(due -> due.format() == format).count());
  }

  public List<String> readFirstLessonIds(List<Lesson> curriculum) {
    Set<String> unreviewedWordIds =
        inDueOrder.stream()
            .filter(DueCard::isUnreviewed)
            .map(due -> due.held().wordId())
            .collect(Collectors.toUnmodifiableSet());
    return curriculum.stream()
        .filter(lesson ->
            lesson.words().stream().map(LessonWord::id).anyMatch(unreviewedWordIds::contains))
        .map(Lesson::id)
        .toList();
  }
}
