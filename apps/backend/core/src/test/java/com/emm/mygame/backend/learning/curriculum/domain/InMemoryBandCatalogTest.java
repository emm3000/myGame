package com.emm.mygame.backend.learning.curriculum.domain;

class InMemoryBandCatalogTest extends BandCatalogContractTest {

  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();

  @Override
  protected void listWord(Band band, String headword) {
    bands.listWord(band, headword);
  }

  @Override
  protected void listChromeWord(Band band, String headword) {
    bands.listChromeWord(band, headword);
  }

  @Override
  protected String teach(Band band, String headword) {
    String lessonId = "lesson-of-" + headword;
    bands.addLesson(band, lessonId);
    return lessonId;
  }

  @Override
  protected BandCatalog bandCatalog() {
    return bands;
  }
}
