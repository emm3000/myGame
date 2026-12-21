package com.emm.mygame.backend.placement.domain;

import java.util.List;

public record PlacementAnswers(List<PlacementAnswer> answers) {

  public PlacementAnswers {
    answers = List.copyOf(answers);
  }

  public int rightCountOf(List<PlacementQuestion> questions) {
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
        .flatMap(answer -> question.choiceOf(answer.choiceId()))
        .orElseThrow(InvalidPlacementAnswersException::new);
  }
}
