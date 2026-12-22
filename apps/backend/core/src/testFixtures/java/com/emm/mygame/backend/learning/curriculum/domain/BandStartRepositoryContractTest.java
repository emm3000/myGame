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

  private static final BandStart LATER_START_OF_THE_FIRST_BAND =
      new BandStart(Band.ONE, Instant.parse("2026-12-22T08:00:00Z"));

  protected abstract BandStartRepository starts();

  @Test
  void answers_no_start_for_a_player_who_started_no_band() {
    assertThat(starts().findStarts(ANA)).isEmpty();
  }

  @Test
  void answers_the_starts_in_band_order_whatever_the_order_they_were_added_in() {
    starts().addIfAbsent(ANA, THIRD_BAND);
    starts().addIfAbsent(ANA, FIRST_BAND);
    starts().addIfAbsent(ANA, SECOND_BAND);

    assertThat(starts().findStarts(ANA)).containsExactly(FIRST_BAND, SECOND_BAND, THIRD_BAND);
  }

  @Test
  void leaves_out_the_starts_of_another_player() {
    starts().addIfAbsent(ANA, FIRST_BAND);
    starts().addIfAbsent(BRUNO, SECOND_BAND);

    assertThat(starts().findStarts(ANA)).containsExactly(FIRST_BAND);
  }

  @Test
  void keeps_the_first_instant_of_a_band_started_twice() {
    starts().addIfAbsent(ANA, FIRST_BAND);

    starts().addIfAbsent(ANA, LATER_START_OF_THE_FIRST_BAND);

    assertThat(starts().findStarts(ANA)).containsExactly(FIRST_BAND);
  }

  @Test
  void keeps_one_start_of_a_band_for_each_player() {
    starts().addIfAbsent(BRUNO, FIRST_BAND);

    starts().addIfAbsent(ANA, LATER_START_OF_THE_FIRST_BAND);

    assertThat(starts().findStarts(ANA)).containsExactly(LATER_START_OF_THE_FIRST_BAND);
    assertThat(starts().findStarts(BRUNO)).containsExactly(FIRST_BAND);
  }

  @Test
  void answers_the_instant_of_a_start_to_the_millisecond() {
    var startedMidSecond = new BandStart(Band.ONE, Instant.parse("2026-12-20T08:00:00.123Z"));
    starts().addIfAbsent(ANA, startedMidSecond);

    assertThat(starts().findStarts(ANA)).containsExactly(startedMidSecond);
  }

  @Test
  void drops_what_an_instant_holds_below_the_millisecond() {
    starts()
        .addIfAbsent(ANA, new BandStart(Band.ONE, Instant.parse("2026-12-20T08:00:00.123999Z")));

    assertThat(starts().findStarts(ANA))
        .containsExactly(new BandStart(Band.ONE, Instant.parse("2026-12-20T08:00:00.123Z")));
  }
}
