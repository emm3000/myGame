package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public record TakenPlacement(
    Instant begunAt, List<PlacementSample> samples, List<PlacementScore> scores)
    implements Placement {

  public TakenPlacement {
    samples = List.copyOf(samples);
    scores = List.copyOf(scores);
  }

  public Optional<PlacementSample> askedSample(List<BandStart> starts) {
    if (!scores.stream().allMatch(PlacementScore::isPlacedOut)) {
      return Optional.empty();
    }
    return samples.stream()
        .filter(sample -> !isScored(sample.band()))
        .findFirst()
        .filter(asked -> starts.stream().noneMatch(start -> start.band() == asked.band()));
  }

  private boolean isScored(Band band) {
    return scores.stream().anyMatch(score -> score.band() == band);
  }
}
