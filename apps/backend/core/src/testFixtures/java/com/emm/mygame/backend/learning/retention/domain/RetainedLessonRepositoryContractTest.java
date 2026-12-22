package com.emm.mygame.backend.learning.retention.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class RetainedLessonRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final RetainedLesson RETAINED_FIRST =
      new RetainedLesson("lesson-2", Instant.parse("2026-12-20T08:00:00Z"));
  private static final RetainedLesson RETAINED_LAST =
      new RetainedLesson("lesson-1", Instant.parse("2026-12-21T08:00:00Z"));

  private static final RetainedLesson RETAINED_AGAIN =
      new RetainedLesson(RETAINED_FIRST.lessonId(), Instant.parse("2026-12-22T08:00:00Z"));

  protected abstract RetainedLessonRepository retainedLessons();

  @Test
  void answers_no_lesson_for_a_player_who_retained_none() {
    assertThat(retainedLessons().findRetainedLessons(ANA)).isEmpty();
  }

  @Test
  void answers_the_lessons_in_the_order_they_were_retained() {
    retainedLessons().addIfAbsent(ANA, RETAINED_LAST);
    retainedLessons().addIfAbsent(ANA, RETAINED_FIRST);

    assertThat(retainedLessons().findRetainedLessons(ANA))
        .containsExactly(RETAINED_FIRST, RETAINED_LAST);
  }

  @Test
  void keeps_the_first_instant_of_a_lesson_saved_twice() {
    retainedLessons().addIfAbsent(ANA, RETAINED_FIRST);

    retainedLessons().addIfAbsent(ANA, RETAINED_AGAIN);

    assertThat(retainedLessons().findRetainedLessons(ANA)).containsExactly(RETAINED_FIRST);
  }

  @Test
  void orders_the_lessons_of_one_instant_with_every_capital_before_a_small_letter() {
    Instant sameInstant = Instant.parse("2026-12-20T08:00:00Z");
    var smallLetter = new RetainedLesson("lesson-a", sameInstant);
    var capital = new RetainedLesson("lesson-B", sameInstant);
    retainedLessons().addIfAbsent(ANA, smallLetter);
    retainedLessons().addIfAbsent(ANA, capital);

    assertThat(retainedLessons().findRetainedLessons(ANA)).containsExactly(capital, smallLetter);
  }

  @Test
  void drops_what_an_instant_holds_below_the_millisecond() {
    retainedLessons()
        .addIfAbsent(
            ANA, new RetainedLesson("lesson-1", Instant.parse("2026-12-20T08:00:00.123999Z")));

    assertThat(retainedLessons().findRetainedLessons(ANA))
        .containsExactly(new RetainedLesson("lesson-1", Instant.parse("2026-12-20T08:00:00.123Z")));
  }

  @Test
  void orders_the_lessons_saved_in_one_millisecond_by_id() {
    retainedLessons()
        .addIfAbsent(
            ANA, new RetainedLesson("lesson-2", Instant.parse("2026-12-20T08:00:00.123456Z")));
    retainedLessons()
        .addIfAbsent(
            ANA, new RetainedLesson("lesson-1", Instant.parse("2026-12-20T08:00:00.123789Z")));

    Instant sameMillisecond = Instant.parse("2026-12-20T08:00:00.123Z");
    assertThat(retainedLessons().findRetainedLessons(ANA))
        .containsExactly(
            new RetainedLesson("lesson-1", sameMillisecond),
            new RetainedLesson("lesson-2", sameMillisecond));
  }

  @Test
  void leaves_out_the_lessons_of_another_player() {
    retainedLessons().addIfAbsent(ANA, RETAINED_FIRST);
    retainedLessons().addIfAbsent(BRUNO, RETAINED_LAST);

    assertThat(retainedLessons().findRetainedLessons(ANA)).containsExactly(RETAINED_FIRST);
  }

  @Test
  void keeps_one_instant_of_a_lesson_for_each_player() {
    retainedLessons().addIfAbsent(BRUNO, RETAINED_FIRST);

    retainedLessons().addIfAbsent(ANA, RETAINED_AGAIN);

    assertThat(retainedLessons().findRetainedLessons(ANA)).containsExactly(RETAINED_AGAIN);
    assertThat(retainedLessons().findRetainedLessons(BRUNO)).containsExactly(RETAINED_FIRST);
  }
}
