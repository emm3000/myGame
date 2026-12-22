package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.answers.domain.TypedAnswerRule;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.InMemoryCardRepository;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import com.emm.mygame.backend.learning.retention.domain.InMemoryRetainedLessonRepository;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewRating;
import com.emm.mygame.backend.learning.reviews.domain.InMemoryPendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.InMemoryReviewLog;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.ReviewNotDueException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownChoiceException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import com.emm.mygame.backend.learning.reviews.domain.WordNotHeldException;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SubmitReviewAnswerTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);

  private static final String FLOWER = "word-48";
  private static final String FLOWER_CHOICE = "b6c25682";
  private static final String GIFT_CHOICE = "69bdaef5";

  private static final String SCHOOL = "word-7";
  private static final String CLEAN_UP = "word-62";
  private static final MemoryCard RECALLED = new CardInReview(ENTERED_AT, recalled(1), false);

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryCardRepository cards = new InMemoryCardRepository();
  private final InMemoryPendingReviewRepository pendingReviews =
      new InMemoryPendingReviewRepository();
  private final InMemoryReviewLog reviewLog = new InMemoryReviewLog();

  @BeforeEach
  void teach_ana_the_words_of_the_record() {
    teachAnaUnder(Scaffold.ES);
    lessons.addLesson(
        new Lesson(
            "lesson-3",
            "Dinner at home",
            LessonTopic.DAY_TO_DAY,
            Stream.of("word-38", "word-32", "word-60", "word-53", FLOWER, "word-61")
                .map(SubmitReviewAnswerTest::wordOf)
                .toList()));
    lessons.addLesson(
        new Lesson(
            "lesson-4",
            "A day at school",
            LessonTopic.DAY_TO_DAY,
            List.of(wordWritten(SCHOOL, "school"), wordWritten(CLEAN_UP, "clean up"))));
  }

  @Test
  void the_choice_of_the_asked_word_is_good() {
    holdEveryWord();

    assertThat(ratedAnswer(FLOWER_CHOICE).rated().rating()).isEqualTo(MemoryRating.GOOD);
  }

  @Test
  void the_choice_of_another_word_is_again() {
    holdEveryWord();

    assertThat(ratedAnswer(GIFT_CHOICE).rated().rating()).isEqualTo(MemoryRating.AGAIN);
  }

  @ParameterizedTest
  @ValueSource(strings = {FLOWER, "", "B6C25682", " b6c25682"})
  void an_answer_that_is_no_offered_choice_is_refused(String answer) {
    holdEveryWord();

    assertThatThrownBy(() -> answer(answer)).isInstanceOf(UnknownChoiceException.class);
  }

  @Test
  void a_word_the_learner_does_not_hold_is_no_choice() {
    hold(FLOWER, ENTERED);

    assertThatThrownBy(() -> answer(GIFT_CHOICE)).isInstanceOf(UnknownChoiceException.class);
  }

  @Test
  void a_refused_choice_leaves_the_card_as_it_was() {
    hold(FLOWER, ENTERED);

    assertThatThrownBy(() -> answer("no-choice")).isInstanceOf(UnknownChoiceException.class);

    assertThatFlowerWasNotRated(ENTERED);
  }

  @Test
  void a_choice_is_answered_once() {
    holdEveryWord();
    answer(FLOWER_CHOICE);

    assertThatThrownBy(() -> answer(FLOWER_CHOICE)).isInstanceOf(ReviewNotDueException.class);
  }

  @Test
  void an_answer_shows_the_word_in_its_first_form() {
    holdEveryWord();

    assertThat(ratedAnswer(FLOWER_CHOICE).word()).isEqualTo("the word-48");
  }

  @Test
  void an_answer_shows_the_gloss_under_a_spanish_scaffold() {
    holdEveryWord();

    assertThat(ratedAnswer(FLOWER_CHOICE).meaning()).isEqualTo("glosa");
  }

  @Test
  void an_answer_shows_the_definition_under_no_scaffold() {
    holdEveryWord();
    teachAnaUnder(Scaffold.NONE);

    assertThat(ratedAnswer(FLOWER_CHOICE).meaning()).isEqualTo("a definition");
  }

  @Test
  void a_word_no_lesson_teaches_is_refused_as_unknown() {
    hold("word-999", ENTERED);

    assertThatThrownBy(() -> answer("word-999", FLOWER_CHOICE))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_word_the_learner_holds_no_card_of_is_refused() {
    assertThatThrownBy(() -> answer(FLOWER_CHOICE)).isInstanceOf(WordNotHeldException.class);
  }

  @Test
  void a_review_not_yet_due_is_refused_before_its_choice_is_read() {
    hold(FLOWER, new EnteredCard(NOW.plusMillis(1)));

    assertThatThrownBy(() -> answer("no-choice")).isInstanceOf(ReviewNotDueException.class);
  }

  @Test
  void a_typed_sentence_is_not_graded_yet() {
    MemoryCard typed = new CardInReview(ENTERED_AT, recalled(7), false);
    hold(FLOWER, typed);

    assertThatThrownBy(() -> answer("my private answer"))
        .isInstanceOf(UnsupportedOperationException.class)
        .hasMessageNotContaining("my private answer");

    assertThatFlowerWasNotRated(typed);
  }

  @Test
  void a_right_word_is_good() {
    hold(SCHOOL, RECALLED);

    assertThat(ratedAnswer(SCHOOL, "school").rated().rating()).isEqualTo(MemoryRating.GOOD);
  }

  @Test
  void a_right_word_after_a_hint_is_hard() {
    hold(SCHOOL, RECALLED);
    keepWaiting(SCHOOL, new PendingReview(true, null, null, null));

    assertThat(ratedAnswer(SCHOOL, "school").rated().rating()).isEqualTo(MemoryRating.HARD);
  }

  @ParameterizedTest
  @ValueSource(strings = {"garden", ""})
  void a_word_that_is_not_the_asked_one_is_again(String typed) {
    hold(SCHOOL, RECALLED);

    assertThat(ratedAnswer(SCHOOL, typed).rated().rating()).isEqualTo(MemoryRating.AGAIN);
  }

  @Test
  void a_first_near_miss_rates_nothing() {
    hold(SCHOOL, RECALLED);

    assertThat(answer(SCHOOL, "schol")).isEqualTo(new NearMissAnswer());

    assertThat(cards.findCards(ANA)).containsExactly(new HeldCard(SCHOOL, RECALLED));
    assertThat(reviewLog.entries()).isEmpty();
  }

  @Test
  void a_unit_typed_without_its_space_is_a_near_miss() {
    hold(CLEAN_UP, RECALLED);

    assertThat(answer(CLEAN_UP, "cleanup")).isEqualTo(new NearMissAnswer());
  }

  @Test
  void a_near_miss_keeps_the_frame_that_was_waiting() {
    hold(SCHOOL, RECALLED);
    keepWaiting(SCHOOL, new PendingReview(false, "We're at ____.", null, null));

    answer(SCHOOL, "schol");

    assertThat(waiting(SCHOOL).shownFrame()).contains("We're at ____.");
  }

  @Test
  void a_first_near_miss_waits_as_it_was_typed() {
    hold(SCHOOL, RECALLED);

    answer(SCHOOL, " Schol");

    assertThat(waiting(SCHOOL).nearMissAnswer()).contains(" Schol");
  }

  @Test
  void a_right_word_after_a_near_miss_is_hard() {
    hold(SCHOOL, RECALLED);
    answer(SCHOOL, "schol");

    assertThat(ratedAnswer(SCHOOL, "school").rated().rating()).isEqualTo(MemoryRating.HARD);
  }

  @Test
  void a_second_near_miss_is_again() {
    hold(SCHOOL, RECALLED);
    answer(SCHOOL, "schol");

    assertThat(answer(SCHOOL, "shool"))
        .isInstanceOfSatisfying(
            RatedAnswer.class,
            second -> assertThat(second.rated().rating()).isEqualTo(MemoryRating.AGAIN));
  }

  @Test
  void a_near_miss_keeps_the_hint_that_was_waiting() {
    hold(SCHOOL, RECALLED);
    keepWaiting(SCHOOL, new PendingReview(true, null, null, null));

    answer(SCHOOL, "schol");

    assertThat(waiting(SCHOOL).isHintShown()).isTrue();
  }

  @Test
  void a_card_on_a_learning_step_is_graded_by_its_choice() {
    hold(FLOWER, new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, recalled(2.5), false));

    assertThatThrownBy(() -> answer("no-choice")).isInstanceOf(UnknownChoiceException.class);
  }

  @Test
  void a_command_never_prints_its_answer() {
    assertThat(new SubmitReviewAnswerCommand(ANA, FLOWER, "my private answer"))
        .asString()
        .doesNotContain("my private answer");
  }

  private void teachAnaUnder(Scaffold scaffold) {
    players.register(new Player(ANA, "ana@example.com", scaffold, 0, null));
  }

  private void holdEveryWord() {
    Stream.of("word-38", "word-32", "word-60", "word-53", FLOWER, "word-61")
        .forEach(wordId -> hold(wordId, ENTERED));
  }

  private void hold(String wordId, MemoryCard card) {
    cards.saveAll(ANA, List.of(new HeldCard(wordId, card)));
  }

  private AnsweredReview answer(String answer) {
    return answer(FLOWER, answer);
  }

  private void keepWaiting(String wordId, PendingReview pending) {
    pendingReviews.saveAll(ANA, Map.of(wordId, pending));
  }

  private PendingReview waiting(String wordId) {
    return pendingReviews.find(ANA, wordId).orElseThrow();
  }

  private RatedAnswer ratedAnswer(String answer) {
    return ratedAnswer(FLOWER, answer);
  }

  private RatedAnswer ratedAnswer(String wordId, String answer) {
    return (RatedAnswer) answer(wordId, answer);
  }

  private AnsweredReview answer(String wordId, String answer) {
    var rating =
        new DueReviewRating(
            cards,
            pendingReviews,
            reviewLog,
            new InMemoryRetainedLessonRepository(),
            MemoryTerms.DEFAULT);
    var submitReviewAnswer =
        new SubmitReviewAnswer(
            players,
            new DueReviewAdmission(lessons, cards, MemoryTerms.DEFAULT),
            new TypedAnswerRule(lessons),
            pendingReviews,
            rating,
            Clock.fixed(NOW, ZoneOffset.UTC));
    return submitReviewAnswer.execute(new SubmitReviewAnswerCommand(ANA, wordId, answer));
  }

  private void assertThatFlowerWasNotRated(MemoryCard card) {
    assertThat(cards.findCards(ANA)).containsExactly(new HeldCard(FLOWER, card));
    assertThat(reviewLog.entries()).isEmpty();
  }

  private static RecalledMemory recalled(double stability) {
    return new RecalledMemory(stability, 5, NOW.minus(Duration.ofDays(8)), MemoryRating.GOOD);
  }

  private static LessonWord wordOf(String wordId) {
    return wordWritten(wordId, "the " + wordId, wordId);
  }

  private static LessonWord wordWritten(String wordId, String... acceptedForms) {
    return new LessonWord(
        wordId,
        List.of(acceptedForms),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
