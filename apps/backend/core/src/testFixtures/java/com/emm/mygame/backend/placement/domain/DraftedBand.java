package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import java.util.stream.IntStream;

public final class DraftedBand {

  private static final int WORD_COUNT = 30;

  private DraftedBand() {}

  public static void fill(
      Band band, InMemoryPlacementWordCatalog words, InMemoryBandCatalog bands) {
    bands.addLesson(band, "lesson-of-band-" + band);
    IntStream.rangeClosed(1, WORD_COUNT)
        .mapToObj(number -> "word-" + (band.ordinal() * WORD_COUNT + number))
        .forEach(name -> {
          bands.listWord(band, name);
          words.add(
              band,
              new PlacementWord(name, name, name, "gloss-" + name, "definition-" + name, false));
        });
  }
}
