package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.domain.HeldCard;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record NewlyRetainedLesson(String lessonId, List<String> words) {

  public NewlyRetainedLesson {
    words = List.copyOf(words);
  }

  public static NewlyRetainedLesson of(Lesson lesson, List<HeldCard> learnerCards) {
    Set<String> heldWordIds =
        learnerCards.stream().map(HeldCard::wordId).collect(Collectors.toUnmodifiableSet());
    List<String> heldWords =
        lesson.words().stream()
            .filter(word -> heldWordIds.contains(word.id()))
            .map(word -> word.acceptedForms().getFirst())
            .toList();
    return new NewlyRetainedLesson(lesson.id(), heldWords);
  }
}
