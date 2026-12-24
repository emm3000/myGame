package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FrameDrawTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");

  private static final WordFrame ANCHOR =
      new WordFrame("We have a new home in this town.", "We have a new ____ in this town.");
  private static final WordFrame SCHOOL =
      new WordFrame("My home is near the school.", "My ____ is near the school.");
  private static final WordFrame WORK =
      new WordFrame("They work at home every week.", "They work at ____ every week.");
  private static final WordFrame KITCHEN =
      new WordFrame("Her home has a big kitchen.", "Her ____ has a big kitchen.");

  private static final LaterFrame FROM_LESSON_2 = new LaterFrame("lesson-2", SCHOOL);
  private static final LaterFrame FROM_LESSON_3 = new LaterFrame("lesson-3", WORK);
  private static final LaterFrame FROM_LESSON_4 = new LaterFrame("lesson-4", KITCHEN);

  private static final FrameDraw AT_LESSON_1 = drawAt("lesson-1");
  private static final FrameDraw AT_LESSON_3 = drawAt("lesson-1", "lesson-2", "lesson-3");

  @Test
  void a_recall_shows_the_anchor_while_the_stage_reaches_no_later_frame() {
    LessonWord home = homeWith(FROM_LESSON_2, FROM_LESSON_3);

    assertThat(AT_LESSON_1.chooseRecallFrame(home, reviewedAfter(1))).isEqualTo(ANCHOR);
  }

  @Test
  void a_recall_changes_its_frame_with_the_last_review_as_hono_does() {
    LessonWord home = homeWith(FROM_LESSON_2, FROM_LESSON_3);

    assertThat(framesOfSixReviews(home))
        .containsExactly(SCHOOL, SCHOOL, SCHOOL, WORK, SCHOOL, WORK);
  }

  @Test
  void a_frame_past_the_stage_is_never_drawn() {
    LessonWord home = homeWith(FROM_LESSON_4, FROM_LESSON_2, FROM_LESSON_3);

    assertThat(framesOfSixReviews(home)).doesNotContain(KITCHEN);
  }

  @Test
  void the_index_of_a_frame_counts_the_ones_past_the_stage() {
    LessonWord home = homeWith(FROM_LESSON_4, FROM_LESSON_2, FROM_LESSON_3);

    assertThat(framesOfSixReviews(home)).containsExactly(WORK, SCHOOL, SCHOOL, WORK, WORK, SCHOOL);
  }

  @Test
  void two_reads_before_the_next_review_show_the_same_frame() {
    LessonWord home = homeWith(FROM_LESSON_2, FROM_LESSON_3);

    String firstRead = AT_LESSON_3.chooseShownFrame(home, reviewedAfter(4));
    String secondRead =
        drawAt("lesson-1", "lesson-2", "lesson-3").chooseShownFrame(home, reviewedAfter(4));

    assertThat(secondRead).isEqualTo(firstRead).isEqualTo(WORK.gappedFrame());
  }

  @Test
  void a_recognition_shows_the_whole_anchor_when_the_stage_reaches_later_frames() {
    LessonWord home = homeWith(FROM_LESSON_2, FROM_LESSON_3);

    assertThat(AT_LESSON_3.chooseShownFrame(home, new EnteredCard(ENTERED_AT)))
        .isEqualTo(ANCHOR.frame());
  }

  @Test
  void a_recall_shows_its_frame_with_the_gap() {
    LessonWord home = homeWith(FROM_LESSON_2);
    var inRelearning =
        new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, memoryAfter(1, 3), false);

    assertThat(AT_LESSON_3.chooseShownFrame(home, inRelearning)).isEqualTo(SCHOOL.gappedFrame());
  }

  @Test
  void a_sentence_shows_its_frame_with_the_gap() {
    LessonWord home = homeWith(FROM_LESSON_2);
    var stable = new CardInReview(ENTERED_AT, memoryAfter(1, 30), false);

    assertThat(AT_LESSON_3.chooseShownFrame(home, stable)).isEqualTo(SCHOOL.gappedFrame());
  }

  private static List<WordFrame> framesOfSixReviews(LessonWord word) {
    return IntStream.rangeClosed(1, 6)
        .mapToObj(minutes -> AT_LESSON_3.chooseRecallFrame(word, reviewedAfter(minutes)))
        .toList();
  }

  private static FrameDraw drawAt(String... lessonIds) {
    return new FrameDraw(new Stage(List.of(lessonIds)));
  }

  private static LessonWord homeWith(LaterFrame... laterFrames) {
    return new LessonWord(
        "home", List.of("home"), "hogar", "the place where you live", ANCHOR, List.of(laterFrames));
  }

  private static MemoryCard reviewedAfter(int minutes) {
    return new CardInReview(ENTERED_AT, memoryAfter(minutes, 3), false);
  }

  private static RecalledMemory memoryAfter(int minutes, double stabilityDays) {
    return new RecalledMemory(
        stabilityDays, 5, ENTERED_AT.plus(Duration.ofMinutes(minutes)), MemoryRating.GOOD);
  }
}
