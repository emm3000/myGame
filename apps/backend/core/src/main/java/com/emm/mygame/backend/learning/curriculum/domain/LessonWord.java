package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;

public record LessonWord(
    String id,
    List<String> acceptedForms,
    String gloss,
    String definition,
    WordFrame anchorFrame,
    List<LaterFrame> laterFrames) {

  public LessonWord {
    acceptedForms = List.copyOf(acceptedForms);
    laterFrames = List.copyOf(laterFrames);
  }

  public String meaningUnder(Scaffold scaffold) {
    return scaffold.meaningOf(gloss, definition);
  }
}
