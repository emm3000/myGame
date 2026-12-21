package com.emm.mygame.backend.placement.domain;

import java.time.Instant;
import java.util.List;

public record TakenPlacement(
    Instant begunAt, List<PlacementSample> samples, List<PlacementScore> scores)
    implements Placement {

  public TakenPlacement {
    samples = List.copyOf(samples);
    scores = List.copyOf(scores);
  }
}
