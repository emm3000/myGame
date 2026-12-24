package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import java.util.List;
import java.util.Optional;

public record OpenTexts(List<Text> newestFirst) {

  public OpenTexts {
    newestFirst = List.copyOf(newestFirst);
  }

  public static OpenTexts of(List<Text> texts, Stage stage) {
    return new OpenTexts(
        stage.lessonIds().reversed().stream()
            .flatMap(
                lessonId -> texts.stream().filter(text -> text.fromLessonId().equals(lessonId)))
            .toList());
  }

  public Optional<Text> newestText() {
    return newestFirst.stream().findFirst();
  }

  public Optional<Text> find(String textId) {
    return newestFirst.stream().filter(text -> text.id().equals(textId)).findFirst();
  }
}
