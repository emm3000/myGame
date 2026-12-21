package com.emm.mygame.backend.learning.overview.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.type;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class LearnerReaderContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Instant EARLIER = Instant.parse("2026-12-19T08:00:00.123Z");
  private static final Instant LATER = Instant.parse("2026-12-20T08:00:00.456Z");

  private static final StoredLearner NEW_LEARNER =
      new StoredLearner(List.of(), List.of(), List.of(), List.of(), Scaffold.ES, 0);

  private static final StoredLearner LEARNER =
      new StoredLearner(
          List.of(
              new HeldCard(
                  "food",
                  new CardInReview(
                      EARLIER,
                      new RecalledMemory(46.3169, 2.0975, LATER, MemoryRating.GOOD),
                      true)),
              new HeldCard("school", new EnteredCard(EARLIER))),
          List.of("lesson-1", "lesson-2"),
          List.of(new BandStart(Band.ONE, EARLIER), new BandStart(Band.TWO, LATER)),
          List.of(
              new PlacementScore(Band.ONE, 30, EARLIER), new PlacementScore(Band.TWO, 12, LATER)),
          Scaffold.NONE,
          3);

  protected abstract LearnerReader learners();

  protected abstract void store(PlayerId playerId, StoredLearner learner);

  @Test
  void answers_no_learner_for_a_player_with_no_account() {
    assertThat(learners().find(ANA)).isEmpty();
  }

  @Test
  void answers_a_new_player_with_nothing_stored() {
    store(ANA, NEW_LEARNER);

    assertThat(learners().find(ANA)).contains(NEW_LEARNER);
  }

  @Test
  void answers_all_a_learner_stored() {
    store(ANA, LEARNER);

    assertThat(learners().find(ANA)).contains(LEARNER);
  }

  @Test
  void answers_every_digit_of_a_stability() {
    double stability = 0.1 + 0.2;
    var memory = new RecalledMemory(stability, 5, LATER, MemoryRating.GOOD);
    store(ANA, holding(new HeldCard("school", new CardInReview(EARLIER, memory, false))));

    assertThat(read().cards())
        .singleElement()
        .extracting(HeldCard::card, type(CardInReview.class))
        .extracting(card -> card.memory().stability())
        .isEqualTo(stability);
  }

  @Test
  void leaves_out_what_another_learner_stored() {
    store(BRUNO, LEARNER);
    store(ANA, NEW_LEARNER);

    assertThat(learners().find(ANA)).contains(NEW_LEARNER);
  }

  @Test
  void answers_the_cards_with_every_capital_before_a_small_letter() {
    var smallLetter = new HeldCard("april", new EnteredCard(EARLIER));
    var capital = new HeldCard("Monday", new EnteredCard(LATER));
    store(ANA, holding(smallLetter, capital));

    assertThat(read().cards()).containsExactly(capital, smallLetter);
  }

  @Test
  void answers_the_retained_lessons_with_every_capital_before_a_small_letter() {
    store(
        ANA,
        new StoredLearner(
            List.of(), List.of("lesson-a", "lesson-B"), List.of(), List.of(), Scaffold.ES, 0));

    assertThat(read().retainedLessonIds()).containsExactly("lesson-B", "lesson-a");
  }

  @Test
  void answers_the_band_starts_in_band_order() {
    var first = new BandStart(Band.ONE, LATER);
    var second = new BandStart(Band.TWO, EARLIER);
    store(
        ANA,
        new StoredLearner(List.of(), List.of(), List.of(second, first), List.of(), Scaffold.ES, 0));

    assertThat(read().bandStarts()).containsExactly(first, second);
  }

  @Test
  void answers_the_placement_scores_in_band_order() {
    var first = new PlacementScore(Band.ONE, 30, LATER);
    var second = new PlacementScore(Band.TWO, 12, EARLIER);
    store(
        ANA,
        new StoredLearner(List.of(), List.of(), List.of(), List.of(second, first), Scaffold.ES, 0));

    assertThat(read().placementScores()).containsExactly(first, second);
  }

  private StoredLearner read() {
    return learners().find(ANA).orElseThrow();
  }

  private static StoredLearner holding(HeldCard... cards) {
    return new StoredLearner(List.of(cards), List.of(), List.of(), List.of(), Scaffold.ES, 0);
  }
}
