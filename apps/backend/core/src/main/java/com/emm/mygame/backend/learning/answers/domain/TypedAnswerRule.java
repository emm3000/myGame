package com.emm.mygame.backend.learning.answers.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import java.util.List;
import java.util.stream.IntStream;

public class TypedAnswerRule {

  private static final int NEAR_MISS_MINIMUM_LETTERS = 4;

  private final LessonCatalog lessons;

  public TypedAnswerRule(LessonCatalog lessons) {
    this.lessons = lessons;
  }

  public TypedAnswerGrade gradeOf(String answer, List<String> acceptedForms) {
    String typed = new NormalizedAnswer(answer).text();
    List<String> forms =
        acceptedForms.stream().map(form -> new NormalizedAnswer(form).text()).toList();
    if (forms.contains(typed)) {
      return TypedAnswerGrade.CORRECT;
    }
    return forms.stream().anyMatch(form -> isNearMissOfForm(typed, form))
        ? TypedAnswerGrade.NEAR_MISS
        : TypedAnswerGrade.WRONG;
  }

  private boolean isNearMissOfForm(String typed, String form) {
    return form.contains(" ") ? isNearMissOfUnit(typed, form) : isNearMissOfWord(typed, form);
  }

  private boolean isNearMissOfUnit(String typed, String unit) {
    if (isUnitWithOneSpaceDropped(typed, unit)) {
      return true;
    }
    List<String> typedWords = List.of(typed.split(" ", -1));
    List<String> unitWords = List.of(unit.split(" ", -1));
    if (typedWords.size() != unitWords.size()) {
      return false;
    }
    int[] slips =
        IntStream.range(0, unitWords.size())
            .filter(at -> !typedWords.get(at).equals(unitWords.get(at)))
            .toArray();
    return slips.length == 1 && isNearMissOfWord(typedWords.get(slips[0]), unitWords.get(slips[0]));
  }

  private static boolean isUnitWithOneSpaceDropped(String typed, String unit) {
    return IntStream.range(0, unit.length())
        .filter(at -> unit.charAt(at) == ' ')
        .anyMatch(space -> typed.equals(unit.substring(0, space) + unit.substring(space + 1)));
  }

  private boolean isNearMissOfWord(String typed, String word) {
    return !lessons.isHeadword(typed)
        && word.codePoints().count() >= NEAR_MISS_MINIMUM_LETTERS
        && AlignmentDistance.between(typed, word) == 1;
  }
}
