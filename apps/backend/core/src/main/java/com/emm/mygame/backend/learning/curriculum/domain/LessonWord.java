package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;
import java.util.Locale;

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

  public static boolean isUnitLemma(String lemma) {
    return lemma.contains(" ");
  }

  public boolean isUnit() {
    return isUnitLemma(acceptedForms.getFirst());
  }

  public String headword() {
    return acceptedForms.getFirst().toLowerCase(Locale.ROOT);
  }

  public String meaningUnder(Scaffold scaffold) {
    return scaffold.chooseMeaning(gloss, definition);
  }
}
