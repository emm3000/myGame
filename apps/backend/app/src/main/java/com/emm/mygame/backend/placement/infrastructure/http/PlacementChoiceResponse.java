package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementChoice;

record PlacementChoiceResponse(String choiceId, String gloss) {

  static PlacementChoiceResponse of(PlacementChoice choice, Scaffold scaffold) {
    return new PlacementChoiceResponse(choice.choiceId(), choice.word().meaningUnder(scaffold));
  }
}
