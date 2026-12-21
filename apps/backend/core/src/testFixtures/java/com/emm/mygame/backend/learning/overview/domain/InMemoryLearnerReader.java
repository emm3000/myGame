package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryLearnerReader implements LearnerReader {

  private final Map<PlayerId, StoredLearner> learners = new HashMap<>();

  public void store(PlayerId playerId, StoredLearner learner) {
    learners.put(
        playerId,
        new StoredLearner(
            sorted(learner.cards(), Comparator.comparing(HeldCard::wordId)),
            sorted(learner.retainedLessonIds(), Comparator.naturalOrder()),
            sorted(learner.bandStarts(), Comparator.comparing(BandStart::band)),
            sorted(learner.placementScores(), Comparator.comparing(PlacementScore::band)),
            learner.scaffold(),
            learner.scaffoldVersion()));
  }

  @Override
  public Optional<StoredLearner> find(PlayerId playerId) {
    return Optional.ofNullable(learners.get(playerId));
  }

  private static <T> List<T> sorted(List<T> stored, Comparator<T> order) {
    return stored.stream().sorted(order).toList();
  }
}
