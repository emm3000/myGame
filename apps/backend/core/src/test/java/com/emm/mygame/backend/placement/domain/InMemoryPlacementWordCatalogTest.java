package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;

class InMemoryPlacementWordCatalogTest extends PlacementWordCatalogContractTest {

  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();

  @Override
  protected void add(Band band, PlacementWord word) {
    words.add(band, word);
  }

  @Override
  protected PlacementWordCatalog placementWords() {
    return words;
  }
}
