package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class InMemoryBandCatalog implements BandCatalog {

  private final Map<Band, List<BandWord>> words = new EnumMap<>(Band.class);
  private final Set<Band> taughtBands = EnumSet.noneOf(Band.class);

  public void listWord(Band band, String headword) {
    words.computeIfAbsent(band, _ -> new ArrayList<>()).add(new BandWord(headword));
  }

  public void addLesson(Band band) {
    taughtBands.add(band);
  }

  @Override
  public List<BandWord> wordsOfBand(Band band) {
    return List.copyOf(words.getOrDefault(band, List.of()));
  }

  @Override
  public boolean hasLessons(Band band) {
    return taughtBands.contains(band);
  }
}
