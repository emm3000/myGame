package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.placement.domain.PlacementAnswer;
import jakarta.validation.constraints.NotEmpty;

record PlacementAnswerRequest(@NotEmpty String wordId, @NotEmpty String choiceId) {

  PlacementAnswer toAnswer() {
    return new PlacementAnswer(wordId, choiceId);
  }
}
