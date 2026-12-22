package com.emm.mygame.backend.placement.domain;

import java.util.List;
import java.util.Optional;

public record PlacementAnswers(List<PlacementAnswer> answers) {

  public PlacementAnswers {
    answers = List.copyOf(answers);
  }

  public int countRightAnswers(List<PlacementQuestion> questions) {
    if (answers.size() != questions.size()) {
      throw new InvalidPlacementAnswersException();
    }
    List<PlacementQuestion> right =
        questions.stream()
            .filter(question -> choiceMadeIn(question).word().equals(question.word()))
            .toList();
    return right.size();
  }

  private PlacementChoice choiceMadeIn(PlacementQuestion question) {
    return answers.stream()
        .filter(answer -> answer.wordId().equals(question.word().id()))
        .findFirst()
        .flatMap(answer -> choiceOfferedBy(question, answer.choiceId()))
        .orElseThrow(InvalidPlacementAnswersException::new);
  }

  private static Optional<PlacementChoice> choiceOfferedBy(
      PlacementQuestion question, String choiceId) {
    return question.choices().stream()
        .filter(choice -> choice.choiceId().equals(choiceId))
        .findFirst();
  }
}
