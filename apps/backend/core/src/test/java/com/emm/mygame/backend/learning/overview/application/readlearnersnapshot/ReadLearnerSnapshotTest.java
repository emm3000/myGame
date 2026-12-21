package com.emm.mygame.backend.learning.overview.application.readlearnersnapshot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.overview.domain.InMemoryLearnerReader;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReadLearnerSnapshotTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant BEFORE_THE_READ = Instant.parse("2026-12-20T08:00:00Z");
  private static final Duration READ_TIME = Duration.ofSeconds(2);
  private static final StoredLearner LEARNER =
      new StoredLearner(List.of(), List.of("lesson-1"), List.of(), List.of(), Scaffold.ES, 1);

  private Instant now = BEFORE_THE_READ;

  private final InMemoryLearnerReader learners =
      new InMemoryLearnerReader() {
        @Override
        public Optional<StoredLearner> find(PlayerId playerId) {
          now = now.plus(READ_TIME);
          return super.find(playerId);
        }
      };

  private final Clock movingClock = ((InstantSource) () -> now).withZone(ZoneOffset.UTC);

  @Test
  void a_snapshot_carries_the_instant_before_its_read() {
    learners.store(ANA, LEARNER);

    assertThat(read()).isEqualTo(new LearnerSnapshot(LEARNER, BEFORE_THE_READ));
  }

  @Test
  void a_player_deleted_before_the_read_has_no_snapshot() {
    assertThatThrownBy(this::read).isInstanceOf(NoSuchElementException.class);
  }

  private LearnerSnapshot read() {
    return new ReadLearnerSnapshot(learners, movingClock)
        .execute(new ReadLearnerSnapshotCommand(ANA));
  }
}
