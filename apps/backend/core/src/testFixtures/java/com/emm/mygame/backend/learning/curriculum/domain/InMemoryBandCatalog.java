package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryBandCatalog implements BandCatalog {

  private final Map<Band, List<BandWord>> words = new EnumMap<>(Band.class);
  private final Map<String, Band> lessonBands = new HashMap<>();

  public void listWord(Band band, String headword) {
    list(band, new BandWord(headword, false));
  }

  public void listChromeWord(Band band, String headword) {
    list(band, new BandWord(headword, true));
  }

  public void addLesson(Band band, String lessonId) {
    lessonBands.put(lessonId, band);
  }

  @Override
  public Optional<Band> findBandOfLesson(String lessonId) {
    return Optional.ofNullable(lessonBands.get(lessonId));
  }

  @Override
  public List<BandWord> findWordsOfBand(Band band) {
    return List.copyOf(words.getOrDefault(band, List.of()));
  }

  @Override
  public boolean hasLessons(Band band) {
    return lessonBands.containsValue(band);
  }

  private void list(Band band, BandWord word) {
    words.computeIfAbsent(band, _ -> new ArrayList<>()).add(word);
  }
}
