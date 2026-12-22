package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class InMemoryPlacementWordCatalog implements PlacementWordCatalog {

  private final Map<Band, List<PlacementWord>> words = new EnumMap<>(Band.class);

  public void add(Band band, PlacementWord word) {
    words.computeIfAbsent(band, _ -> new ArrayList<>()).add(word);
  }

  @Override
  public List<PlacementWord> findPlacementWords(Band band) {
    return List.copyOf(words.getOrDefault(band, List.of()));
  }
}
