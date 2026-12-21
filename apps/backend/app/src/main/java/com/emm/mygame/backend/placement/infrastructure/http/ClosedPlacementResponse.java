package com.emm.mygame.backend.placement.infrastructure.http;

import java.util.List;

record ClosedPlacementResponse(String kind, List<Object> scores) implements PlacementResponse {

  ClosedPlacementResponse {
    scores = List.copyOf(scores);
  }
}
