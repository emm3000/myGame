package com.emm.mygame.backend.placement.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

public abstract class PlacementRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Placement FIRST_SKIP =
      new SkippedPlacement(Instant.parse("2026-12-20T08:00:00.123Z"));
  private static final Placement LATER_SKIP =
      new SkippedPlacement(Instant.parse("2026-12-21T08:00:00Z"));

  private static final Instant BEGUN_AT = Instant.parse("2026-12-20T09:00:00.456Z");
  private static final PlacementSample BAND_ONE_SAMPLE =
      new PlacementSample(Band.ONE, List.of("word-90", "word-17", "word-44"));
  private static final PlacementSample BAND_TWO_SAMPLE =
      new PlacementSample(Band.TWO, List.of("word-301", "word-205"));

  private static final PlacementScore BAND_ONE_SCORE =
      new PlacementScore(Band.ONE, 29, Instant.parse("2026-12-20T09:10:00Z"));
  private static final PlacementScore BAND_TWO_SCORE =
      new PlacementScore(Band.TWO, 12, Instant.parse("2026-12-20T09:20:00.789Z"));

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
  void finds_a_taken_placement_with_the_instant_it_began() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));

    assertThat(placements().find(ANA))
        .get(InstanceOfAssertFactories.type(TakenPlacement.class))
        .extracting(TakenPlacement::begunAt)
        .isEqualTo(BEGUN_AT);
  }

  @Test
  void finds_the_words_of_a_sample_in_the_order_they_were_drawn() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));

    assertThat(placements().find(ANA)).contains(taken(BAND_ONE_SAMPLE));
  }

  @Test
  void finds_the_samples_in_band_order_whatever_the_order_they_were_added_in() {
    placements().add(ANA, taken(BAND_TWO_SAMPLE, BAND_ONE_SAMPLE));

    assertThat(placements().find(ANA)).contains(taken(BAND_ONE_SAMPLE, BAND_TWO_SAMPLE));
  }

  @Test
  void finds_no_sample_of_a_band_added_with_no_words() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE, new PlacementSample(Band.TWO, List.of())));

    assertThat(placements().find(ANA)).contains(taken(BAND_ONE_SAMPLE));
  }

  @Test
  void keeps_the_words_of_one_player_from_another() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));
    placements().add(BRUNO, taken(BAND_TWO_SAMPLE));

    assertThat(placements().find(ANA)).contains(taken(BAND_ONE_SAMPLE));
  }

  @Test
  void refuses_a_taken_placement_over_one_taken_before() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));

    assertThatThrownBy(() -> placements().add(ANA, taken(BAND_TWO_SAMPLE)))
        .isInstanceOf(PlacementAlreadyStoredException.class);
  }

  @Test
  void leaves_the_first_taken_placement_as_it_was_when_a_second_is_refused() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));

    catchThrowable(() -> placements().add(ANA, taken(BAND_TWO_SAMPLE)));

    assertThat(placements().find(ANA)).contains(taken(BAND_ONE_SAMPLE));
  }

  @Test
  void finds_the_scores_in_band_order_with_their_instants() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE, BAND_TWO_SAMPLE));

    placements().addScore(ANA, BAND_TWO_SCORE);
    placements().addScore(ANA, BAND_ONE_SCORE);

    assertThat(scoresOf(ANA)).containsExactly(BAND_ONE_SCORE, BAND_TWO_SCORE);
  }

  @Test
  void finds_the_scores_a_placement_was_added_with() {
    placements()
        .add(ANA, new TakenPlacement(BEGUN_AT, List.of(BAND_ONE_SAMPLE), List.of(BAND_ONE_SCORE)));

    assertThat(scoresOf(ANA)).containsExactly(BAND_ONE_SCORE);
  }

  @Test
  void keeps_the_scores_of_one_player_from_another() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));
    placements().add(BRUNO, taken(BAND_ONE_SAMPLE));

    placements().addScore(BRUNO, BAND_ONE_SCORE);

    assertThat(scoresOf(ANA)).isEmpty();
  }

  @Test
  void refuses_a_second_score_for_a_band() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));
    placements().addScore(ANA, BAND_ONE_SCORE);

    assertThatThrownBy(() -> placements().addScore(ANA, laterScoreOfBandOne()))
        .isInstanceOf(PlacementScoreAlreadyStoredException.class);
  }

  @Test
  void leaves_the_first_score_as_it_was_when_a_second_is_refused() {
    placements().add(ANA, taken(BAND_ONE_SAMPLE));
    placements().addScore(ANA, BAND_ONE_SCORE);

    catchThrowable(() -> placements().addScore(ANA, laterScoreOfBandOne()));

    assertThat(scoresOf(ANA)).containsExactly(BAND_ONE_SCORE);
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

  private List<PlacementScore> scoresOf(PlayerId playerId) {
    return assertThat(placements().find(playerId))
        .get(InstanceOfAssertFactories.type(TakenPlacement.class))
        .actual()
        .scores();
  }

  private static PlacementScore laterScoreOfBandOne() {
    return new PlacementScore(Band.ONE, 3, Instant.parse("2026-12-21T09:10:00Z"));
  }

  private static Placement taken(PlacementSample... samples) {
    return new TakenPlacement(BEGUN_AT, List.of(samples), List.of());
  }
}
