package com.emm.mygame.backend.learning.guidance.domain;

import com.emm.mygame.backend.learning.frames.domain.OpenTexts;
import com.emm.mygame.backend.learning.frames.domain.Text;
import java.util.Optional;

public record LessonToStudy(String lessonId, OpenTexts openTexts) implements LearnerNextStep {

  public Optional<Text> newestText() {
    return openTexts.newestFirst().stream().findFirst();
  }
}
