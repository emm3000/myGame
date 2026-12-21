package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class BandStartRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final BandStart FIRST_BAND =
      new BandStart(Band.ONE, Instant.parse("2026-12-20T08:00:00Z"));
  private static final BandStart SECOND_BAND =
      new BandStart(Band.TWO, Instant.parse("2026-12-19T08:00:00Z"));
  private static final BandStart THIRD_BAND =
      new BandStart(Band.THREE, Instant.parse("2026-12-21T08:00:00Z"));

  protected abstract BandStartRepository starts();

  protected abstract void store(PlayerId playerId, BandStart start);

  @Test
  void answers_no_start_for_a_player_who_started_no_band() {
    assertThat(starts().startsOf(ANA)).isEmpty();
  }

  @Test
  void answers_the_starts_in_band_order_whatever_the_order_they_were_stored_in() {
    store(ANA, THIRD_BAND);
    store(ANA, FIRST_BAND);
    store(ANA, SECOND_BAND);

    assertThat(starts().startsOf(ANA)).containsExactly(FIRST_BAND, SECOND_BAND, THIRD_BAND);
  }

  @Test
  void leaves_out_the_starts_of_another_player() {
    store(ANA, FIRST_BAND);
    store(BRUNO, SECOND_BAND);

    assertThat(starts().startsOf(ANA)).containsExactly(FIRST_BAND);
  }

  @Test
  void answers_the_instant_of_a_start_to_the_millisecond() {
    var startedMidSecond = new BandStart(Band.ONE, Instant.parse("2026-12-20T08:00:00.123Z"));
    store(ANA, startedMidSecond);

    assertThat(starts().startsOf(ANA)).containsExactly(startedMidSecond);
  }
}
