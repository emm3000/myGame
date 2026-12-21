package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;

public interface BandCatalog {

  List<BandWord> wordsOfBand(Band band);

  boolean hasLessons(Band band);
}
