package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StageTest {

  private static final Lesson CHROME_LESSON = DraftedLesson.of("lesson-1", "home", "story");
  private static final Lesson FIRST_OF_BAND_1 = DraftedLesson.of("lesson-2", "child", "school");
  private static final Lesson UNIT_LESSON = DraftedLesson.of("lesson-3", "clean up", "find out");
  private static final Lesson SECOND_OF_BAND_1 = DraftedLesson.of("lesson-4", "book", "family");
  private static final Lesson ONLY_OF_BAND_2 = DraftedLesson.of("lesson-5", "kitchen", "glass");

  private final InMemoryBandCatalog catalog = new InMemoryBandCatalog();

  @BeforeEach
  void place_each_band_lesson_in_its_band() {
    catalog.addLesson(Band.ONE, "lesson-2");
    catalog.addLesson(Band.ONE, "lesson-4");
    catalog.addLesson(Band.TWO, "lesson-5");
  }

  @Test
  void a_learner_with_no_card_reached_no_lesson() {
    assertThat(stageOf(Set.of()).lessonIds()).isEmpty();
  }

  @Test
  void a_lesson_with_one_card_is_reached() {
    assertThat(stageOf(Set.of("lesson-1-story")).lessonIds()).containsExactly("lesson-1");
  }

  @Test
  void the_reached_lessons_come_in_the_order_of_the_curriculum() {
    assertThat(stageOf(cardsOf(FIRST_OF_BAND_1, CHROME_LESSON)).lessonIds())
        .containsExactly("lesson-1", "lesson-2");
  }

  @Test
  void a_lesson_of_a_placed_out_band_is_reached_with_no_card() {
    assertThat(stageOf(cardsOf(CHROME_LESSON), Band.ONE).lessonIds())
        .containsExactly("lesson-1", "lesson-2", "lesson-4");
  }

  @Test
  void the_stage_stops_at_the_first_unreached_lesson() {
    assertThat(stageOf(cardsOf(CHROME_LESSON, SECOND_OF_BAND_1, ONLY_OF_BAND_2)).lessonIds())
        .containsExactly("lesson-1");
  }

  @Test
  void the_stage_stops_at_an_unstudied_chrome_lesson_no_band_places_out() {
    assertThat(stageOf(Set.of(), Band.ONE, Band.TWO).lessonIds()).isEmpty();
  }

  @Test
  void an_unstudied_unit_lesson_does_not_stop_the_stage() {
    assertThat(stageOf(cardsOf(CHROME_LESSON, FIRST_OF_BAND_1, SECOND_OF_BAND_1)).lessonIds())
        .containsExactly("lesson-1", "lesson-2", "lesson-4");
  }

  @Test
  void a_studied_unit_lesson_is_never_in_the_stage() {
    assertThat(stageOf(cardsOf(CHROME_LESSON, FIRST_OF_BAND_1, UNIT_LESSON)).lessonIds())
        .containsExactly("lesson-1", "lesson-2");
  }

  private Stage stageOf(Set<String> heldWordIds, Band... placedOut) {
    return Stage.of(
        List.of(CHROME_LESSON, FIRST_OF_BAND_1, UNIT_LESSON, SECOND_OF_BAND_1, ONLY_OF_BAND_2),
        heldWordIds,
        new PlacedOutBands(Set.of(placedOut)),
        catalog);
  }

  private static Set<String> cardsOf(Lesson... studied) {
    return Arrays.stream(studied)
        .flatMap(lesson -> lesson.words().stream())
        .map(LessonWord::id)
        .collect(Collectors.toUnmodifiableSet());
  }
}
