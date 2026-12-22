package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.InMemoryCardRepository;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DueReviewAdmissionTest {

  private static final PlayerId LEARNER = new PlayerId(new UUID(0, 1));
  private static final Instant LAST_REVIEW_AT = Instant.parse("2026-12-21T09:00:00Z");
  private static final Instant DUE_AT = Instant.parse("2026-12-21T09:01:00Z");
  private static final Lesson SCHOOL_LESSON = lessonOf("school", "child");

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryCardRepository cards = new InMemoryCardRepository();
  private final DueReviewAdmission admission =
      new DueReviewAdmission(lessons, cards, MemoryTerms.DEFAULT);

  @BeforeEach
  void teach_the_school_lesson() {
    lessons.addLesson(SCHOOL_LESSON);
  }

  @Test
  void refuses_a_held_and_due_word_no_lesson_teaches() {
    hold("castle");

    assertThatThrownBy(() -> admission.admit(LEARNER, "castle", DUE_AT))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void refuses_a_taught_word_the_learner_holds_no_card_of() {
    hold("child");

    assertThatThrownBy(() -> admission.admit(LEARNER, "school", DUE_AT))
        .isInstanceOf(WordNotHeldException.class);
  }

  @Test
  void refuses_a_review_one_millisecond_before_its_due_instant() {
    hold("school");

    assertThatThrownBy(() -> admission.admit(LEARNER, "school", DUE_AT.minusMillis(1)))
        .isInstanceOfSatisfying(
            ReviewNotDueException.class, refusal -> assertThat(refusal.dueAt()).isEqualTo(DUE_AT));
  }

  @Test
  void admits_a_review_at_its_due_instant() {
    hold("school");

    assertThat(admission.admit(LEARNER, "school", DUE_AT))
        .isEqualTo(
            new DueReview(
                new TaughtWord(SCHOOL_LESSON, wordOf("school")),
                cardOf("school"),
                List.of(cardOf("school"))));
  }

  @Test
  void hands_over_every_card_the_learner_holds() {
    hold("school");
    hold("castle");

    assertThat(admission.admit(LEARNER, "school", DUE_AT).learnerCards())
        .extracting(HeldCard::wordId)
        .containsExactly("castle", "school");
  }

  @Test
  void a_word_neither_taught_nor_held_is_refused_as_unknown() {
    assertThatThrownBy(() -> admission.admit(LEARNER, "castle", DUE_AT))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_word_neither_taught_nor_due_is_refused_as_unknown() {
    hold("castle");

    assertThatThrownBy(() -> admission.admit(LEARNER, "castle", DUE_AT.minusMillis(1)))
        .isInstanceOf(UnknownWordException.class);
  }

  private void hold(String wordId) {
    cards.saveAll(LEARNER, List.of(cardOf(wordId)));
  }

  private static HeldCard cardOf(String wordId) {
    var memory = new RecalledMemory(2.5, 5, LAST_REVIEW_AT, MemoryRating.AGAIN);
    return new HeldCard(
        wordId, new CardOnStep(LAST_REVIEW_AT, StepPhase.LEARNING, 0, memory, false));
  }

  private static Lesson lessonOf(String... wordIds) {
    return new Lesson(
        "lesson-1",
        "At school",
        LessonTopic.DAY_TO_DAY,
        List.of(wordIds).stream().map(DueReviewAdmissionTest::wordOf).toList());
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
