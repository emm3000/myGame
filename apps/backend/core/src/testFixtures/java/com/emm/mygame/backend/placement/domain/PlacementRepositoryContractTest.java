package com.emm.mygame.backend.placement.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class PlacementRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Placement FIRST_SKIP =
      new SkippedPlacement(Instant.parse("2026-12-20T08:00:00.123Z"));
  private static final Placement LATER_SKIP =
      new SkippedPlacement(Instant.parse("2026-12-21T08:00:00Z"));

  protected abstract PlacementRepository placements();

  @Test
  void finds_no_placement_of_a_player_who_decided_nothing() {
    assertThat(placements().find(ANA)).isEmpty();
  }

  @Test
  void finds_a_skip_with_its_instant() {
    placements().add(ANA, FIRST_SKIP);

    assertThat(placements().find(ANA)).contains(FIRST_SKIP);
  }

  @Test
  void keeps_the_placement_of_one_player_from_another() {
    placements().add(ANA, FIRST_SKIP);
    placements().add(BRUNO, LATER_SKIP);

    assertThat(placements().find(ANA)).contains(FIRST_SKIP);
  }

  @Test
  void refuses_a_second_placement_of_one_player() {
    placements().add(ANA, FIRST_SKIP);

    assertThatThrownBy(() -> placements().add(ANA, LATER_SKIP))
        .isInstanceOf(PlacementAlreadyStoredException.class);
  }

  @Test
  void leaves_the_first_placement_as_it_was_when_a_second_is_refused() {
    placements().add(ANA, FIRST_SKIP);

    catchThrowable(() -> placements().add(ANA, LATER_SKIP));

    assertThat(placements().find(ANA)).contains(FIRST_SKIP);
  }
}
