package com.emm.mygame.backend.learning.overview.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StoredLearnerTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final HeldCard HOME = new HeldCard("home", new EnteredCard(ENTERED_AT));
  private static final HeldCard CHILD = new HeldCard("child", new EnteredCard(ENTERED_AT));

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();

  @BeforeEach
  void teach_three_lessons_the_second_in_band_one() {
    lessons.addLesson(lessonOf("lesson-1", "home"));
    lessons.addLesson(lessonOf("lesson-2", "child"));
    lessons.addLesson(lessonOf("lesson-3", "kitchen"));
    bands.addLesson(Band.ONE, "lesson-2");
  }

  @Test
  void holds_each_word_it_has_a_card_of() {
    StoredLearner learner = learnerWith(List.of(HOME, CHILD), List.of());

    assertThat(learner.heldWordIds()).containsExactlyInAnyOrder("home", "child");
  }

  @Test
  void the_stage_holds_each_lesson_its_cards_reached() {
    StoredLearner studiedTwoLessons = learnerWith(List.of(HOME, CHILD), List.of());

    assertThat(studiedTwoLessons.findStage(lessons, bands).lessonIds())
        .containsExactly("lesson-1", "lesson-2");
  }

  @Test
  void the_stage_holds_the_lesson_of_a_band_it_placed_out_of() {
    var passed = new PlacementScore(Band.ONE, 29, ENTERED_AT);
    StoredLearner placedOutOfBandOne = learnerWith(List.of(HOME), List.of(passed));

    assertThat(placedOutOfBandOne.findStage(lessons, bands).lessonIds())
        .containsExactly("lesson-1", "lesson-2");
  }

  private static StoredLearner learnerWith(List<HeldCard> cards, List<PlacementScore> scores) {
    return new StoredLearner(cards, List.of(), List.of(), scores, Scaffold.ES, 0);
  }

  private static Lesson lessonOf(String id, String word) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        List.of(
            new LessonWord(
                word,
                List.of(word),
                "glosa",
                "a definition",
                new WordFrame("It is here.", "It is ____."),
                List.of())));
  }
}
