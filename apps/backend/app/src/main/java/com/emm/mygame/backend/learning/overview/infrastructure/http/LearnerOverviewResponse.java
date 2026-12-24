package com.emm.mygame.backend.learning.overview.infrastructure.http;

import java.util.List;

public record LearnerOverviewResponse(
    List<LearnerLessonResponse> lessons,
    List<TextTitleResponse> texts,
    List<BandLineResponse> bandLines,
    LearningResponse learning,
    int stableWordCount,
    int retainedWordCount,
    NextStepResponse nextStep,
    String chromePhase,
    String scaffold,
    int scaffoldVersion,
    String nextDueAt,
    String readAt) {

  public LearnerOverviewResponse {
    lessons = List.copyOf(lessons);
    texts = List.copyOf(texts);
    bandLines = List.copyOf(bandLines);
  }

  @Override
  public String toString() {
    return "LearnerOverviewResponse[lessons=redacted, texts=redacted, nextStep=redacted, "
        + "nextDueAt=%s, readAt=%s]".formatted(nextDueAt, readAt);
  }
}
