package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OpenTextsTest {

  private static final Text OF_LESSON_2 = textOf("text-1", "lesson-2");
  private static final Text OF_LESSON_3 = textOf("text-2", "lesson-3");

  @Test
  void a_text_whose_lesson_the_stage_has_not_reached_is_not_open() {
    assertThat(openAt(List.of(OF_LESSON_2, OF_LESSON_3), "lesson-1", "lesson-2"))
        .containsExactly(OF_LESSON_2);
  }

  @Test
  void the_text_of_the_newest_lesson_of_the_stage_comes_first() {
    assertThat(openAt(List.of(OF_LESSON_2, OF_LESSON_3), "lesson-1", "lesson-2", "lesson-3"))
        .containsExactly(OF_LESSON_3, OF_LESSON_2);
  }

  @Test
  void two_texts_of_one_lesson_keep_the_order_of_the_file() {
    Text secondOfLesson2 = textOf("text-0", "lesson-2");

    assertThat(openAt(List.of(OF_LESSON_2, secondOfLesson2, OF_LESSON_3), "lesson-2", "lesson-3"))
        .containsExactly(OF_LESSON_3, OF_LESSON_2, secondOfLesson2);
  }

  @Test
  void the_newest_text_is_the_one_of_the_newest_lesson_of_the_stage() {
    var stage = new Stage(List.of("lesson-1", "lesson-2", "lesson-3"));

    assertThat(OpenTexts.of(List.of(OF_LESSON_2, OF_LESSON_3), stage).newestText())
        .contains(OF_LESSON_3);
  }

  @Test
  void there_is_no_newest_text_when_no_text_is_open() {
    var stage = new Stage(List.of("lesson-1"));

    assertThat(OpenTexts.of(List.of(OF_LESSON_2, OF_LESSON_3), stage).newestText()).isEmpty();
  }

  @Test
  void a_placed_out_band_opens_the_text_of_its_lesson() {
    var bands = new InMemoryBandCatalog();
    bands.addLesson(Band.ONE, "lesson-2");
    Stage placedOutOfBandOne =
        Stage.of(
            List.of(lessonOf("lesson-1", "home"), lessonOf("lesson-2", "child")),
            Set.of("home"),
            new PlacedOutBands(Set.of(Band.ONE)),
            bands);

    assertThat(OpenTexts.of(List.of(OF_LESSON_2, OF_LESSON_3), placedOutOfBandOne).newestFirst())
        .containsExactly(OF_LESSON_2);
  }

  private static List<Text> openAt(List<Text> texts, String... reachedLessonIds) {
    return OpenTexts.of(texts, new Stage(List.of(reachedLessonIds))).newestFirst();
  }

  private static Text textOf(String id, String fromLessonId) {
    return new Text(id, fromLessonId, "A New Course", List.of("I live in a little old house."));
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
