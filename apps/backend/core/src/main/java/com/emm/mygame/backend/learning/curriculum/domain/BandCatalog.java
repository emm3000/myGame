package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.Optional;

public interface BandCatalog {

  Optional<Band> bandOfLesson(String lessonId);

  List<BandWord> wordsOfBand(Band band);

  boolean hasLessons(Band band);
}
