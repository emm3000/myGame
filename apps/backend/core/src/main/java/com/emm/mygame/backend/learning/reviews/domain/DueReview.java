package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record DueReview(TaughtWord taught, HeldCard held, List<HeldCard> learnerCards) {

  public DueReview {
    learnerCards = List.copyOf(learnerCards);
  }

  public AnswerGrade gradeChoice(String choiceId) {
    RecognitionChoice chosen =
        recognitionChoices().stream()
            .filter(choice -> choice.choiceId().equals(choiceId))
            .findFirst()
            .orElseThrow(UnknownChoiceException::new);
    return chosen.word().id().equals(held.wordId()) ? AnswerGrade.CORRECT : AnswerGrade.WRONG;
  }

  List<HeldCard> learnerCardsWith(MemoryCard reviewed) {
    return learnerCards.stream()
        .map(card ->
            card.wordId().equals(held.wordId()) ? new HeldCard(held.wordId(), reviewed) : card)
        .toList();
  }

  private List<RecognitionChoice> recognitionChoices() {
    Set<String> heldWordIds =
        learnerCards.stream().map(HeldCard::wordId).collect(Collectors.toUnmodifiableSet());
    return new RecognitionChoices(taught.lesson(), heldWordIds)
        .offerChoices(taught.word(), held.card());
  }
}
