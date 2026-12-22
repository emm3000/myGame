package com.emm.mygame.backend.learning.retention.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class LessonRetentionProgressTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-11-23T09:10:00Z");
  private static final RecalledMemory STABLE_MEMORY =
      new RecalledMemory(7, 2.0975, REVIEWED_AT, MemoryRating.GOOD);
  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);
  private static final MemoryCard RETAINED = new CardInReview(ENTERED_AT, STABLE_MEMORY, true);
  private static final MemoryCard STABLE_NOT_RETAINED =
      new CardInReview(ENTERED_AT, STABLE_MEMORY, false);
  private static final List<Lesson> CURRICULUM =
      List.of(lesson("lesson-1", "home", "school", "work"), lesson("lesson-2", "town", "farm"));

  @Test
  void counts_the_retained_words_among_the_words_held_of_the_lesson() {
    List<HeldCard> cards = List.of(new HeldCard("home", RETAINED), new HeldCard("school", ENTERED));

    assertThat(LessonRetentionProgress.measureFirstUnretainedLesson(CURRICULUM, Set.of(), cards))
        .contains(new LessonRetentionProgress(1, 2));
  }

  @Test
  void counts_a_stable_word_with_no_proof_as_held_only() {
    List<HeldCard> cards =
        List.of(new HeldCard("home", RETAINED), new HeldCard("school", STABLE_NOT_RETAINED));

    assertThat(LessonRetentionProgress.measureFirstUnretainedLesson(CURRICULUM, Set.of(), cards))
        .contains(new LessonRetentionProgress(1, 2));
  }

  @Test
  void counts_in_the_next_lesson_once_a_lesson_is_retained() {
    List<HeldCard> cards =
        List.of(
            new HeldCard("home", RETAINED),
            new HeldCard("town", RETAINED),
            new HeldCard("farm", ENTERED));

    assertThat(
            LessonRetentionProgress.measureFirstUnretainedLesson(
                CURRICULUM, Set.of("lesson-1"), cards))
        .contains(new LessonRetentionProgress(1, 2));
  }

  @Test
  void counts_nothing_while_no_word_is_held_of_the_first_unretained_lesson() {
    List<HeldCard> cardsOfTheLessonAfterIt = List.of(new HeldCard("town", RETAINED));

    assertThat(
            LessonRetentionProgress.measureFirstUnretainedLesson(
                CURRICULUM, Set.of(), cardsOfTheLessonAfterIt))
        .isEmpty();
  }

  @Test
  void counts_nothing_once_every_lesson_is_retained() {
    List<HeldCard> cards = List.of(new HeldCard("home", RETAINED));

    assertThat(
            LessonRetentionProgress.measureFirstUnretainedLesson(
                CURRICULUM, Set.of("lesson-1", "lesson-2"), cards))
        .isEmpty();
  }

  private static Lesson lesson(String id, String... lemmas) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        Stream.of(lemmas).map(LessonRetentionProgressTest::word).toList());
  }

  private static LessonWord word(String lemma) {
    return new LessonWord(
        lemma,
        List.of(lemma),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
