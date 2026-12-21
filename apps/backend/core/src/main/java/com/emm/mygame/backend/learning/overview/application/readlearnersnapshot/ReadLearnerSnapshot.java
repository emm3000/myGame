package com.emm.mygame.backend.learning.overview.application.readlearnersnapshot;

import com.emm.mygame.backend.learning.overview.domain.LearnerReader;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class ReadLearnerSnapshot {

  private final LearnerReader learners;
  private final Clock clock;

  public ReadLearnerSnapshot(LearnerReader learners, Clock clock) {
    this.learners = learners;
    this.clock = clock;
  }

  public LearnerSnapshot execute(ReadLearnerSnapshotCommand command) {
    Instant readAt = clock.instant();
    StoredLearner learner = learners.find(command.playerId()).orElseThrow();
    return new LearnerSnapshot(learner, readAt);
  }
}
