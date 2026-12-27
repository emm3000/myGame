package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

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

  public static String toHeadword(String lemma) {
    return lemma.toLowerCase(Locale.ROOT);
  }

  public boolean isUnit() {
    return isUnitLemma(acceptedForms.getFirst());
  }

  public String headword() {
    return toHeadword(acceptedForms.getFirst());
  }

  public Optional<String> findWholeFrame(String gappedFrame) {
    return Stream.concat(Stream.of(anchorFrame), laterFrames.stream().map(LaterFrame::wordFrame))
        .filter(wordFrame -> wordFrame.gappedFrame().equals(gappedFrame))
        .map(WordFrame::frame)
        .findFirst();
  }

  public String meaningUnder(Scaffold scaffold) {
    return scaffold.chooseMeaning(gloss, definition);
  }
}
