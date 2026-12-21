package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.util.List;

public record PlacementSample(Band band, List<String> wordIds) {

  public PlacementSample {
    wordIds = List.copyOf(wordIds);
  }
}
