package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementQuestion;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import java.util.List;

record PlacementItemResponse(String wordId, String word, List<PlacementChoiceResponse> choices) {

  PlacementItemResponse {
    choices = List.copyOf(choices);
  }

  static PlacementItemResponse of(PlacementQuestion question, Scaffold scaffold) {
    PlacementWord asked = question.word();
    return new PlacementItemResponse(
        asked.id(),
        asked.word(),
        question.choices().stream()
            .map(choice -> PlacementChoiceResponse.of(choice, scaffold))
            .toList());
  }
}
