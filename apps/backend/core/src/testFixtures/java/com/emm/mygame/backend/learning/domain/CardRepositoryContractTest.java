package com.emm.mygame.backend.learning.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

public abstract class CardRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00.123Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-11-23T09:10:00.456Z");

  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);
  private static final MemoryCard RETAINED =
      new CardInReview(ENTERED_AT, recalled(MemoryRating.GOOD), true);

  protected abstract CardRepository cards();

  static Stream<MemoryCard> cardsOfEachState() {
    return Stream.of(
        ENTERED,
        new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, recalled(MemoryRating.GOOD), false),
        new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 0, recalled(MemoryRating.GOOD), true),
        new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, recalled(MemoryRating.AGAIN), false),
        new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 2, recalled(MemoryRating.GOOD), true),
        new CardInReview(ENTERED_AT, recalled(MemoryRating.EASY), false),
        RETAINED);
  }

  @Test
  void answers_no_card_for_a_player_who_holds_none() {
    assertThat(cards().cardsOf(ANA)).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("cardsOfEachState")
  void answers_a_card_of_each_state_as_it_was_saved(MemoryCard card) {
    save(ANA, new HeldCard("school", card));

    assertThat(cards().cardsOf(ANA)).containsExactly(new HeldCard("school", card));
  }

  @ParameterizedTest
  @EnumSource
  void answers_the_last_rating_of_a_card(MemoryRating rating) {
    var card = new CardInReview(ENTERED_AT, recalled(rating), false);
    save(ANA, new HeldCard("school", card));

    assertThat(cards().cardsOf(ANA)).containsExactly(new HeldCard("school", card));
  }

  @Test
  void answers_every_digit_of_a_stability_with_its_difficulty() {
    var memory = new RecalledMemory(0.1 + 0.2, Math.nextUp(1.0), REVIEWED_AT, MemoryRating.GOOD);
    save(ANA, new HeldCard("school", new CardInReview(ENTERED_AT, memory, false)));

    assertThat(cards().cardsOf(ANA))
        .containsExactly(new HeldCard("school", new CardInReview(ENTERED_AT, memory, false)));
  }

  @Test
  void answers_every_card_of_a_lesson_saved_at_once() {
    var food = new HeldCard("food", RETAINED);
    var school = new HeldCard("school", ENTERED);
    save(ANA, food, school);

    assertThat(cards().cardsOf(ANA)).containsExactly(food, school);
  }

  @Test
  void answers_the_cards_with_every_capital_before_a_small_letter() {
    var smallLetter = new HeldCard("april", ENTERED);
    var capital = new HeldCard("Monday", ENTERED);
    save(ANA, smallLetter, capital);

    assertThat(cards().cardsOf(ANA)).containsExactly(capital, smallLetter);
  }

  @Test
  void replaces_every_value_of_a_card_on_its_next_save() {
    var relearning =
        new CardOnStep(
            ENTERED_AT.plusSeconds(1),
            StepPhase.RELEARNING,
            1,
            new RecalledMemory(0.6077, 5.3, REVIEWED_AT.plusSeconds(1), MemoryRating.AGAIN),
            false);
    save(ANA, new HeldCard("school", RETAINED));

    save(ANA, new HeldCard("school", relearning));

    assertThat(cards().cardsOf(ANA)).containsExactly(new HeldCard("school", relearning));
  }

  @Test
  void keeps_the_cards_a_save_does_not_name() {
    var food = new HeldCard("food", RETAINED);
    var school = new HeldCard("school", ENTERED);
    save(ANA, food);

    save(ANA, school);

    assertThat(cards().cardsOf(ANA)).containsExactly(food, school);
  }

  @Test
  void keeps_one_card_of_a_word_for_each_player() {
    var entered = new HeldCard("school", ENTERED);
    var retained = new HeldCard("school", RETAINED);
    save(ANA, entered);

    save(BRUNO, retained);

    assertThat(cards().cardsOf(ANA)).containsExactly(entered);
    assertThat(cards().cardsOf(BRUNO)).containsExactly(retained);
  }

  @Test
  void refuses_one_word_twice_in_a_save() {
    var school = new HeldCard("school", ENTERED);

    assertThatThrownBy(() -> save(ANA, school, school)).isInstanceOf(RuntimeException.class);

    assertThat(cards().cardsOf(ANA)).isEmpty();
  }

  @Test
  void stores_nothing_for_a_save_of_no_card() {
    save(ANA);

    assertThat(cards().cardsOf(ANA)).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("cardsBelowTheMillisecond")
  void drops_what_the_instants_of_a_card_hold_below_the_millisecond(
      MemoryCard card, MemoryCard cut) {
    save(ANA, new HeldCard("school", card));

    assertThat(cards().cardsOf(ANA)).containsExactly(new HeldCard("school", cut));
  }

  static Stream<Arguments> cardsBelowTheMillisecond() {
    Instant enteredAt = ENTERED_AT.plusNanos(999_000);
    RecalledMemory memory =
        new RecalledMemory(46.3169, 2.0975, REVIEWED_AT.plusNanos(999_000), MemoryRating.GOOD);
    return Stream.of(
        Arguments.of(new EnteredCard(enteredAt), ENTERED),
        Arguments.of(
            new CardOnStep(enteredAt, StepPhase.RELEARNING, 0, memory, true),
            new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, recalled(MemoryRating.GOOD), true)),
        Arguments.of(new CardInReview(enteredAt, memory, true), RETAINED));
  }

  private void save(PlayerId playerId, HeldCard... held) {
    cards().saveAll(playerId, List.of(held));
  }

  private static RecalledMemory recalled(MemoryRating lastRating) {
    return new RecalledMemory(46.3169, 2.0975, REVIEWED_AT, lastRating);
  }
}
