package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalogContractTest;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LessonCatalogAdapterTest {

  private LessonFolder folder;

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @Test
  void lesson_10_comes_after_lesson_9() throws IOException {
    appendLesson("lesson-6", "word-6");
    appendLesson("lesson-7", "word-7");
    appendLesson("lesson-8", "word-8");
    appendLesson("lesson-9", "word-9");
    appendLesson("lesson-10", "word-10");

    assertThat(lessonCatalog().lessons())
        .extracting(Lesson::id)
        .containsExactly(
            "lesson-1",
            "lesson-2",
            "lesson-3",
            "lesson-4",
            "lesson-5",
            "lesson-6",
            "lesson-7",
            "lesson-8",
            "lesson-9",
            "lesson-10");
  }

  @Test
  void the_lesson_before_the_first_work_lesson_is_day_to_day() throws IOException {
    assertThat(topicOf("lesson-4")).isEqualTo(LessonTopic.DAY_TO_DAY);
  }

  @Test
  void the_first_work_lesson_is_at_work() throws IOException {
    assertThat(topicOf("lesson-5")).isEqualTo(LessonTopic.WORK);
  }

  @Test
  void a_lesson_after_the_first_work_lesson_is_at_work_with_no_work_word() throws IOException {
    appendLesson("lesson-6", "word-6");

    assertThat(topicOf("lesson-6")).isEqualTo(LessonTopic.WORK);
  }

  @Test
  void a_lesson_of_a_work_word_and_another_is_day_to_day() throws IOException {
    folder.replace("lesson-5.json", "\"word-63\"", "\"word-63\", \"word-6\"");

    assertThat(topicOf("lesson-5")).isEqualTo(LessonTopic.DAY_TO_DAY);
  }

  @Test
  void a_lesson_has_the_theme_of_its_file() throws IOException {
    assertThat(lessonCatalog().findLesson("lesson-2"))
        .map(Lesson::theme)
        .contains("In the kitchen");
  }

  @Test
  void the_words_of_a_lesson_come_in_the_order_of_its_file() throws IOException {
    assertThat(lessonCatalog().findLesson("lesson-3").orElseThrow().words())
        .extracting(LessonWord::id)
        .containsExactly("word-38", "word-32", "word-60", "word-53", "word-48", "word-61");
  }

  @Test
  void the_first_accepted_form_of_a_word_is_its_lemma() throws IOException {
    assertThat(wordOf("word-53").acceptedForms()).containsExactly("gift", "present");
  }

  @Test
  void a_word_has_the_gloss_of_the_lexicon() throws IOException {
    assertThat(wordOf("word-53").gloss()).isEqualTo("regalo");
  }

  @Test
  void a_word_has_the_definition_of_the_lexicon() throws IOException {
    assertThat(wordOf("word-53").definition())
        .isEqualTo("something you give to someone on a birthday");
  }

  @Test
  void the_first_frame_of_a_word_is_its_anchor() throws IOException {
    assertThat(wordOf("lesson-2-1").anchorFrame())
        .isEqualTo(new WordFrame("This is my kitchen.", "This is my ____."));
  }

  @Test
  void a_later_frame_of_a_word_names_the_lesson_it_waits_for() throws IOException {
    assertThat(wordOf("lesson-2-1").laterFrames())
        .containsExactly(
            new LaterFrame(
                "lesson-3", new WordFrame("Dinner is in the kitchen.", "Dinner is in the ____.")),
            new LaterFrame(
                "lesson-5",
                new WordFrame(
                    "I left my laptop in the kitchen.", "I left my laptop in the ____.")));
  }

  @Test
  void a_word_two_lessons_teach_finds_the_first() throws IOException {
    appendLesson("lesson-6", "word-32");

    assertThat(lessonCatalog().findLessonOfWord("word-32")).map(Lesson::id).contains("lesson-3");
  }

  @Test
  void a_lesson_the_curriculum_names_twice_is_found_by_its_id() throws IOException {
    folder.replace("curriculum.json", "\"lesson-5\"]", "\"lesson-5\", \"lesson-2\"]");

    assertThat(lessonCatalog().findLesson("lesson-2")).map(Lesson::id).contains("lesson-2");
  }

  @Test
  void a_frame_word_of_the_list_is_a_headword() throws IOException {
    folder.replace("grammar.json", "\"my\"", "\"school\"");

    assertThat(lessonCatalog().isHeadword("school")).isTrue();
  }

  private void appendLesson(String lessonId, String wordId) throws IOException {
    folder.write(
        lessonId + ".json",
        """
        {"id": "%s", "theme": "At home", "wordIds": ["%s"]}
        """
            .formatted(lessonId, wordId));
    folder.replace("curriculum.json", "\"],", "\", \"%s\"],".formatted(lessonId));
  }

  private LessonTopic topicOf(String lessonId) throws IOException {
    return lessonCatalog().findLesson(lessonId).orElseThrow().topic();
  }

  private LessonWord wordOf(String wordId) throws IOException {
    return lessonCatalog().findLessonOfWord(wordId).orElseThrow().words().stream()
        .filter(word -> word.id().equals(wordId))
        .findFirst()
        .orElseThrow();
  }

  private LessonCatalog lessonCatalog() throws IOException {
    return new LessonCatalogAdapter(folder.read());
  }

  @Nested
  class OnTheRecord extends LessonCatalogContractTest {

    private LessonCatalog lessons;

    @BeforeEach
    void readTheRecord() throws IOException {
      lessons = lessonCatalog();
    }

    @Override
    protected LessonCatalog recordedLessons() {
      return lessons;
    }
  }
}
