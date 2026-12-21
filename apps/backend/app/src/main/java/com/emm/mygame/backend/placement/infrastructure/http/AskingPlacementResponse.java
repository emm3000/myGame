package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.AskingPlacement;
import java.util.List;

record AskingPlacementResponse(
    String kind, int band, List<PlacementItemResponse> items, List<PlacementScoreResponse> scores)
    implements PlacementResponse {

  AskingPlacementResponse {
    items = List.copyOf(items);
    scores = List.copyOf(scores);
  }

  static AskingPlacementResponse of(AskingPlacement asking) {
    return new AskingPlacementResponse(
        "asking",
        numberOf(asking.band()),
        asking.questions().stream()
            .map(question -> PlacementItemResponse.of(question, asking.scaffold()))
            .toList(),
        asking.scores().stream().map(PlacementScoreResponse::of).toList());
  }

  static int numberOf(Band band) {
    return switch (band) {
      case ONE -> 1;
      case TWO -> 2;
      case THREE -> 3;
    };
  }
}
