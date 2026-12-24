package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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

  public Set<String> heldWordIds() {
    return cards.stream().map(HeldCard::wordId).collect(Collectors.toUnmodifiableSet());
  }

  public PlacedOutBands placedOutBands() {
    return PlacedOutBands.of(placementScores);
  }

  public Stage findStage(LessonCatalog lessonCatalog, BandCatalog bandCatalog) {
    return Stage.of(lessonCatalog.lessons(), heldWordIds(), placedOutBands(), bandCatalog);
  }

  public WordSupportRule buildSupportRule(BandCatalog bandCatalog) {
    PlacedOutBands placedOutBands = placedOutBands();
    return new WordSupportRule(
        cards, lesson -> placedOutBands.cover(lesson, bandCatalog), scaffold);
  }
}
