package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.Optional;

public interface BandCatalog {

  Optional<Band> findBandOfLesson(String lessonId);

  List<BandWord> findWordsOfBand(Band band);

  boolean hasLessons(Band band);
}
