package com.emm.mygame.backend.learning.words.domain;

import static com.emm.mygame.backend.learning.memory.domain.MemoryRating.AGAIN;
import static com.emm.mygame.backend.learning.memory.domain.MemoryRating.GOOD;
import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.frames.domain.InMemoryFrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class LearnerWordsRuleTest {

  private static final Instant FIRST_DAY = Instant.parse("2026-12-16T09:00:00Z");
  private static final Instant SECOND_DAY = Instant.parse("2026-12-17T09:00:00Z");
  private static final Instant HARD_WORD_SHOWN_AT = Instant.parse("2026-12-20T01:00:00Z");
  private static final Instant HARD_WORD_KEPT_AT = Instant.parse("2026-12-20T02:00:00Z");
  private static final Instant EVERY_LEARNED_WORD_SHOWN_AT = Instant.parse("2027-01-10T09:00:00Z");

  private static final CardWithReviews HARD_WORD =
      ReviewedCard.atEachDue("school", FIRST_DAY, GOOD, GOOD, AGAIN, GOOD, AGAIN, GOOD);

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryFrameCatalog frames = new InMemoryFrameCatalog();

  LearnerWordsRuleTest() {
    lessons.addLesson(lesson("lesson-1", "work", "school", "home"));
    lessons.addLesson(lesson("lesson-2", "money", "food"));
  }

  @Test
  void the_words_follow_the_order_of_the_curriculum() {
    LearnerWords read =
        showWords(SECOND_DAY, entered("food"), entered("home"), entered("school"), entered("work"));

    assertThat(shownWordIds(read)).containsExactly("work", "school", "home", "food");
  }

  @Test
  void a_card_whose_word_left_the_lessons_is_not_shown() {
    assertThat(shownWordIds(showWords(SECOND_DAY, entered("castle"), entered("home"))))
        .containsExactly("home");
  }

  @Test
  void a_missed_word_that_left_the_lessons_is_not_to_work_on() {
    CardWithReviews missedCastle =
        ReviewedCard.atEachDue("castle", FIRST_DAY, GOOD, GOOD, AGAIN, GOOD, AGAIN, GOOD);

    LearnerWords read = showWords(HARD_WORD_SHOWN_AT, missedCastle, HARD_WORD);

    assertThat(read.toWorkOn().shown()).extracting(WordToWorkOn::wordId).containsExactly("school");
  }

  @Test
  void a_word_more_than_eight_hours_from_its_review_is_shown() {
    assertThat(shownWordIds(showWords(HARD_WORD_SHOWN_AT, HARD_WORD))).containsExactly("school");
  }

  @Test
  void a_kept_word_is_not_shown() {
    assertThat(shownWordIds(showWords(HARD_WORD_KEPT_AT, HARD_WORD))).isEmpty();
  }

  @Test
  void a_kept_word_to_work_on_is_not_named() {
    assertThat(showWords(HARD_WORD_KEPT_AT, HARD_WORD).toWorkOn().shown()).isEmpty();
  }

  @Test
  void a_kept_word_to_work_on_is_counted() {
    assertThat(showWords(HARD_WORD_KEPT_AT, HARD_WORD).toWorkOn().keptCount()).isEqualTo(1);
  }

  @Test
  void a_word_carries_its_standing() {
    LearnerWords read =
        showWords(
            SECOND_DAY,
            ReviewedCard.atEachDue("work", FIRST_DAY, GOOD, GOOD),
            ReviewedCard.atEachDue("school", FIRST_DAY, GOOD, GOOD, GOOD),
            entered("home"));

    assertThat(read.words())
        .extracting(LearnerWord::standing)
        .containsExactly(WordStanding.RECALL, WordStanding.HOLD, WordStanding.RECOGNIZE);
  }

  @Test
  void a_word_is_written_as_its_lemma() {
    assertThat(showWords(SECOND_DAY, entered("home")).words())
        .extracting(LearnerWord::word)
        .containsExactly("the home");
  }

  @Test
  void a_word_means_its_gloss_under_a_scaffold() {
    assertThat(showWords(SECOND_DAY, entered("home")).words())
        .extracting(LearnerWord::meaning)
        .containsExactly("gloss of home");
  }

  @Test
  void a_word_means_its_definition_with_no_scaffold() {
    var stored = new StoredLearnerWords(Scaffold.NONE, List.of(entered("home")));

    assertThat(rule().showWords(stored, SECOND_DAY).words())
        .extracting(LearnerWord::meaning)
        .containsExactly("definition of home");
  }

  @Test
  void a_word_is_read_in_its_anchor_frame() {
    assertThat(showWords(SECOND_DAY, entered("home")).words().getFirst().sentence())
        .containsExactly(new SentenceSpan("Anchor of home.", false));
  }

  @Test
  void a_sentence_marks_each_text_of_its_own_word_alone() {
    frames.addFrame(
        "home",
        new LinkedText("Anchor", "home"),
        new PlainText(" "),
        new LinkedText("of", "work"),
        new PlainText(" "),
        new LinkedText("home", "home"),
        new PlainText("."));

    assertThat(showWords(SECOND_DAY, entered("home")).words().getFirst().sentence())
        .containsExactly(
            new SentenceSpan("Anchor", true),
            new SentenceSpan(" ", false),
            new SentenceSpan("of", false),
            new SentenceSpan(" ", false),
            new SentenceSpan("home", true),
            new SentenceSpan(".", false));
  }

  @Test
  void the_kept_words_are_counted_by_standing_from_recall_on() {
    LearnerWords read =
        showWords(
            Instant.parse("2027-03-01T09:00:00Z"),
            ReviewedCard.atEachDue("home", FIRST_DAY, GOOD),
            ReviewedCard.atEachDue("school", FIRST_DAY, GOOD, GOOD),
            ReviewedCard.atEachDue("work", FIRST_DAY, GOOD, GOOD, GOOD),
            learned("money", FIRST_DAY));

    assertThat(read.keptCounts()).isEqualTo(new KeptCounts(1, 1, 1));
  }

  @Test
  void a_shown_word_is_in_no_kept_count() {
    CardWithReviews heldAndShown = ReviewedCard.atEachDue("work", FIRST_DAY, GOOD, GOOD, GOOD);

    assertThat(showWords(SECOND_DAY, heldAndShown).keptCounts()).isEqualTo(new KeptCounts(0, 0, 0));
  }

  @Test
  void a_word_still_to_be_proved_is_not_learned() {
    CardWithReviews notProved = ReviewedCard.atEachDue("work", SECOND_DAY, GOOD, GOOD, GOOD);

    LearnerWords read = showWords(SECOND_DAY, notProved, learned("school", FIRST_DAY));

    assertThat(read.learnedLastWordIds()).containsExactly("school");
  }

  @Test
  void a_kept_word_is_not_named_among_the_learned_last() {
    LearnerWords read =
        showWords(
            Instant.parse("2027-02-13T08:00:00Z"),
            learned("food", FIRST_DAY),
            learned("school", Instant.parse("2027-01-20T09:00:00Z")));

    assertThat(read.learnedLastWordIds()).containsExactly("school");
  }

  @Test
  void the_two_words_proved_last_are_named_the_latest_first() {
    LearnerWords read =
        showWords(
            EVERY_LEARNED_WORD_SHOWN_AT,
            learned("home", FIRST_DAY),
            learned("school", Instant.parse("2026-12-18T09:00:00Z")),
            learned("work", SECOND_DAY));

    assertThat(read.learnedLastWordIds()).containsExactly("school", "work");
  }

  @Test
  void words_proved_at_one_instant_are_named_by_word_id() {
    LearnerWords read =
        showWords(
            EVERY_LEARNED_WORD_SHOWN_AT,
            learned("work", FIRST_DAY),
            learned("school", FIRST_DAY),
            learned("home", FIRST_DAY));

    assertThat(read.learnedLastWordIds()).containsExactly("home", "school");
  }

  private LearnerWords showWords(Instant readAt, CardWithReviews... cards) {
    return rule().showWords(new StoredLearnerWords(Scaffold.ES, List.of(cards)), readAt);
  }

  private LearnerWordsRule rule() {
    return new LearnerWordsRule(
        lessons,
        frames,
        new KeptWordRule(MemoryTerms.DEFAULT, 28_800),
        new WordsToWorkOnTerms(2, 6, 10));
  }

  private static List<String> shownWordIds(LearnerWords read) {
    return read.words().stream().map(LearnerWord::wordId).toList();
  }

  private static CardWithReviews entered(String wordId) {
    return ReviewedCard.atEachDue(wordId, FIRST_DAY);
  }

  private static CardWithReviews learned(String wordId, Instant enteredAt) {
    return ReviewedCard.atEachDue(wordId, enteredAt, GOOD, GOOD, GOOD, GOOD);
  }

  private static Lesson lesson(String id, String... wordIds) {
    return new Lesson(
        id,
        "Around town",
        LessonTopic.DAY_TO_DAY,
        Stream.of(wordIds).map(LearnerWordsRuleTest::word).toList());
  }

  private static LessonWord word(String wordId) {
    return new LessonWord(
        wordId,
        List.of("the " + wordId, wordId),
        "gloss of " + wordId,
        "definition of " + wordId,
        new WordFrame("Anchor of " + wordId + ".", "Anchor of ____."),
        List.of(new LaterFrame("lesson-1", new WordFrame("Later " + wordId + ".", "Later ____."))));
  }
}
