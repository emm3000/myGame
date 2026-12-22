package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record PlacedOutBands(Set<Band> bands) {

  public PlacedOutBands {
    bands = Set.copyOf(bands);
  }

  public static PlacedOutBands of(List<PlacementScore> scores) {
    return new PlacedOutBands(
        scores.stream()
            .filter(PlacementScore::isPlacedOut)
            .map(PlacementScore::band)
            .collect(Collectors.toUnmodifiableSet()));
  }

  public boolean cover(Lesson lesson, BandCatalog catalog) {
    return catalog.findBandOfLesson(lesson.id()).filter(bands::contains).isPresent();
  }
}
