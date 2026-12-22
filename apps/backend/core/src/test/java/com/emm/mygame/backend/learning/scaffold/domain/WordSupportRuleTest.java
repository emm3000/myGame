package com.emm.mygame.backend.learning.scaffold.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WordSupportRuleTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-11-12T09:10:00Z");
  private static final LessonWord TOWN =
      new LessonWord(
          "town",
          List.of("town"),
          "pueblo",
          "a small city",
          new WordFrame("I live in this town.", "I live in this ____."),
          List.of());
  private static final Lesson TOWN_LESSON =
      new Lesson("lesson-2", "Around town", LessonTopic.DAY_TO_DAY, List.of(TOWN));

  private static final WordSupport GLOSS_BESIDE =
      new WordSupport(SupportPlace.BESIDE, "pueblo", SupportLanguage.ES);
  private static final WordSupport GLOSS_ON_TAP =
      new WordSupport(SupportPlace.ON_TAP, "pueblo", SupportLanguage.ES);
  private static final WordSupport DEFINITION_BESIDE =
      new WordSupport(SupportPlace.BESIDE, "a small city", SupportLanguage.EN);
  private static final WordSupport DEFINITION_ON_TAP =
      new WordSupport(SupportPlace.ON_TAP, "a small city", SupportLanguage.EN);

  @Test
  void a_word_with_no_card_has_its_gloss_beside_it() {
    assertThat(supportWithNoCard(Scaffold.ES)).isEqualTo(GLOSS_BESIDE);
  }

  @Test
  void a_word_never_reviewed_has_its_gloss_beside_it() {
    assertThat(supportWith(new EnteredCard(ENTERED_AT), Scaffold.ES)).isEqualTo(GLOSS_BESIDE);
  }

  @Test
  void a_word_under_7_days_has_its_gloss_beside_it() {
    assertThat(supportWith(inReviewAt(6.99), Scaffold.ES)).isEqualTo(GLOSS_BESIDE);
  }

  @ParameterizedTest
  @ValueSource(doubles = {7, 29.99})
  void a_word_from_7_days_and_under_30_has_its_gloss_on_tap(double stabilityDays) {
    assertThat(supportWith(inReviewAt(stabilityDays), Scaffold.ES)).isEqualTo(GLOSS_ON_TAP);
  }

  @Test
  void a_word_from_30_days_has_its_definition_on_tap() {
    assertThat(supportWith(inReviewAt(30), Scaffold.ES)).isEqualTo(DEFINITION_ON_TAP);
  }

  @Test
  void a_word_on_a_step_is_read_by_its_stability() {
    var relearned = new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, memoryAt(7), false);

    assertThat(supportWith(relearned, Scaffold.ES)).isEqualTo(GLOSS_ON_TAP);
  }

  @Test
  void a_card_of_another_word_leaves_the_gloss_beside_it() {
    var riverCard = new HeldCard("river", inReviewAt(30));

    assertThat(supportOf(List.of(riverCard), _ -> false, Scaffold.ES)).isEqualTo(GLOSS_BESIDE);
  }

  @Test
  void a_placed_out_word_with_no_card_reads_as_at_7_days() {
    assertThat(placedOutSupportWith(List.of(), Scaffold.ES)).isEqualTo(GLOSS_ON_TAP);
  }

  @Test
  void a_placed_out_word_with_a_card_under_7_days_is_read_by_its_card() {
    assertThat(placedOutSupportWith(List.of(held(inReviewAt(6.99))), Scaffold.ES))
        .isEqualTo(GLOSS_BESIDE);
  }

  @Test
  void a_placed_out_word_with_a_card_from_30_days_is_read_by_its_card() {
    assertThat(placedOutSupportWith(List.of(held(inReviewAt(30))), Scaffold.ES))
        .isEqualTo(DEFINITION_ON_TAP);
  }

  @Test
  void a_placed_out_word_never_reviewed_has_its_gloss_beside_it() {
    assertThat(placedOutSupportWith(List.of(held(new EnteredCard(ENTERED_AT))), Scaffold.ES))
        .isEqualTo(GLOSS_BESIDE);
  }

  @Test
  void with_no_scaffold_a_word_with_no_card_has_its_definition_beside_it() {
    assertThat(supportWithNoCard(Scaffold.NONE)).isEqualTo(DEFINITION_BESIDE);
  }

  @Test
  void with_no_scaffold_a_word_under_7_days_has_its_definition_beside_it() {
    assertThat(supportWith(inReviewAt(6.99), Scaffold.NONE)).isEqualTo(DEFINITION_BESIDE);
  }

  @ParameterizedTest
  @ValueSource(doubles = {7, 29.99, 30})
  void with_no_scaffold_a_word_from_7_days_has_its_definition_on_tap(double stabilityDays) {
    assertThat(supportWith(inReviewAt(stabilityDays), Scaffold.NONE)).isEqualTo(DEFINITION_ON_TAP);
  }

  @Test
  void with_no_scaffold_a_placed_out_word_with_no_card_has_its_definition_on_tap() {
    assertThat(placedOutSupportWith(List.of(), Scaffold.NONE)).isEqualTo(DEFINITION_ON_TAP);
  }

  private static WordSupport supportWithNoCard(Scaffold scaffold) {
    return supportOf(List.of(), _ -> false, scaffold);
  }

  private static WordSupport supportWith(MemoryCard card, Scaffold scaffold) {
    return supportOf(List.of(held(card)), _ -> false, scaffold);
  }

  private static WordSupport placedOutSupportWith(List<HeldCard> cards, Scaffold scaffold) {
    return supportOf(cards, TOWN_LESSON::equals, scaffold);
  }

  private static WordSupport supportOf(
      List<HeldCard> cards, Predicate<Lesson> placedOutLessons, Scaffold scaffold) {
    return new WordSupportRule(cards, placedOutLessons, scaffold).chooseSupport(TOWN, TOWN_LESSON);
  }

  private static HeldCard held(MemoryCard card) {
    return new HeldCard("town", card);
  }

  private static MemoryCard inReviewAt(double stabilityDays) {
    return new CardInReview(ENTERED_AT, memoryAt(stabilityDays), false);
  }

  private static RecalledMemory memoryAt(double stabilityDays) {
    return new RecalledMemory(stabilityDays, 2.0975, REVIEWED_AT, MemoryRating.GOOD);
  }
}
