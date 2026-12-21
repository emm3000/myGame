package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import java.util.List;

record ClosedPlacementResponse(String kind, List<PlacementScoreResponse> scores)
    implements PlacementResponse {

  ClosedPlacementResponse {
    scores = List.copyOf(scores);
  }

  static ClosedPlacementResponse of(ClosedPlacement closed) {
    return new ClosedPlacementResponse(
        "closed", closed.scores().stream().map(PlacementScoreResponse::of).toList());
  }
}
