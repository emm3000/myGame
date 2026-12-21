package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.util.List;

public record StoredLearner(
    List<HeldCard> cards,
    List<String> retainedLessonIds,
    List<BandStart> bandStarts,
    List<PlacementScore> placementScores,
    Scaffold scaffold,
    int scaffoldVersion) {

  public StoredLearner {
    cards = List.copyOf(cards);
    retainedLessonIds = List.copyOf(retainedLessonIds);
    bandStarts = List.copyOf(bandStarts);
    placementScores = List.copyOf(placementScores);
  }
}
