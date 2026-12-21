package com.emm.mygame.backend.learning.curriculum.domain;

class InMemoryBandCatalogTest extends BandCatalogContractTest {

  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();

  @Override
  protected void listWord(Band band, String headword) {
    bands.listWord(band, headword);
  }

  @Override
  protected void teach(Band band, String headword) {
    bands.addLesson(band);
  }

  @Override
  protected BandCatalog bandCatalog() {
    return bands;
  }
}
