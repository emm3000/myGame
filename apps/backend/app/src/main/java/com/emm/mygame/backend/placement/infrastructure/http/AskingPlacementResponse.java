package com.emm.mygame.backend.placement.infrastructure.http;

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
        asking.band().number(),
        asking.questions().stream()
            .map(question -> PlacementItemResponse.of(question, asking.scaffold()))
            .toList(),
        asking.scores().stream().map(PlacementScoreResponse::of).toList());
  }

  @Override
  public String toString() {
    return "AskingPlacementResponse[kind=%s, band=%d, items=redacted, scores=%s]"
        .formatted(kind, band, scores);
  }
}
