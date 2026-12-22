package com.emm.mygame.backend.learning.scaffold.domain;

import java.util.List;

public record ChromeLessons(List<ChromeLesson> lessons) {

  public ChromeLessons {
    lessons = List.copyOf(lessons);
    if (lessons.isEmpty()) {
      throw new IllegalArgumentException("there is no chrome lesson");
    }
  }

  public ChromePhase choosePhase(Scaffold scaffold, ChromeProgress progress) {
    return switch (scaffold) {
      case NONE -> ChromePhase.ENGLISH;
      case ES -> phaseUnderScaffold(progress);
    };
  }

  private ChromePhase phaseUnderScaffold(ChromeProgress progress) {
    if (!lessons.stream().allMatch(progress::hasStudied)) {
      return ChromePhase.SCAFFOLD;
    }
    return lessons.stream().allMatch(progress::hasRetained)
        ? ChromePhase.ENGLISH
        : ChromePhase.BOTH;
  }
}
