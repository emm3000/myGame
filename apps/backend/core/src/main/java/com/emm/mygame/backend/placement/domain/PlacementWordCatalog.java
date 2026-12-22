package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.util.List;

public interface PlacementWordCatalog {

  List<PlacementWord> findPlacementWords(Band band);
}
