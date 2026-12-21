package com.emm.mygame.backend.placement.domain;

import java.util.List;
import java.util.Optional;

public record PlacementQuestion(PlacementWord word, List<PlacementChoice> choices) {

  public PlacementQuestion {
    choices = List.copyOf(choices);
  }

  Optional<PlacementChoice> choiceOf(String choiceId) {
    return choices.stream().filter(choice -> choice.choiceId().equals(choiceId)).findFirst();
  }
}
