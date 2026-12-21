package com.emm.mygame.backend.placement.domain;

import java.util.List;

public record ClosedPlacement(List<PlacementScore> scores) implements PlacementView {

  public ClosedPlacement {
    scores = List.copyOf(scores);
  }
}
