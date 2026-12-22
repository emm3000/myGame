package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DueCardsTest {

  private static final Instant DUE_AT = Instant.parse("2026-12-21T09:00:00Z");

  private static final List<Lesson> CURRICULUM =
      List.of(
          lessonOf("lesson-1", "home", "story"),
          lessonOf("lesson-2", "child"),
          lessonOf("lesson-3", "kitchen"));

  @Test
  void a_format_counts_the_due_cards_that_ask_for_it() {
    DueCards due =
        dueCardsOf(
            unreviewed("home"),
            unreviewed("story"),
            unreviewed("child"),
            inReview("work", 6.9),
            inReview("school", 1),
            inReview("kitchen", 7));

    assertThat(due.countOf(ReviewFormat.RECOGNITION)).isEqualTo(3);
    assertThat(due.countOf(ReviewFormat.RECALL)).isEqualTo(2);
    assertThat(due.countOf(ReviewFormat.SENTENCE)).isEqualTo(1);
  }

  @Test
  void a_format_no_due_card_asks_for_counts_zero() {
    assertThat(dueCardsOf(inReview("kitchen", 7)).countOf(ReviewFormat.RECALL)).isZero();
  }

  @Test
  void the_lessons_to_read_first_come_in_curriculum_order() {
    assertThat(readFirstOf(unreviewed("kitchen"), unreviewed("story")))
        .containsExactly("lesson-1", "lesson-3");
  }

  @Test
  void a_lesson_whose_due_cards_were_all_reviewed_is_not_read_first() {
    assertThat(readFirstOf(missed("home"), inReview("story", 1), unreviewed("child")))
        .containsExactly("lesson-2");
  }

  @Test
  void a_lesson_is_read_first_while_one_of_its_due_cards_is_unreviewed() {
    assertThat(readFirstOf(missed("home"), unreviewed("story"))).containsExactly("lesson-1");
  }

  @Test
  void no_lesson_is_read_first_with_no_due_card() {
    assertThat(readFirstOf()).isEmpty();
  }

  private static List<String> readFirstOf(DueCard... due) {
    return dueCardsOf(due).readFirstLessonIds(CURRICULUM);
  }

  private static DueCards dueCardsOf(DueCard... due) {
    return new DueCards(List.of(due));
  }

  private static DueCard unreviewed(String wordId) {
    return dueCardOf(wordId, new EnteredCard(DUE_AT));
  }

  private static DueCard missed(String wordId) {
    return dueCardOf(wordId, new CardOnStep(DUE_AT, StepPhase.LEARNING, 0, memoryOf(1), false));
  }

  private static DueCard inReview(String wordId, double stabilityDays) {
    return dueCardOf(wordId, new CardInReview(DUE_AT, memoryOf(stabilityDays), false));
  }

  private static RecalledMemory memoryOf(double stabilityDays) {
    return new RecalledMemory(stabilityDays, 5, DUE_AT, MemoryRating.AGAIN);
  }

  private static DueCard dueCardOf(String wordId, MemoryCard card) {
    return new DueCard(new HeldCard(wordId, card), DUE_AT);
  }

  private static Lesson lessonOf(String id, String... wordIds) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        Stream.of(wordIds).map(DueCardsTest::wordOf).toList());
  }

  private static LessonWord wordOf(String wordId) {
    return new LessonWord(
        wordId,
        List.of(wordId),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
