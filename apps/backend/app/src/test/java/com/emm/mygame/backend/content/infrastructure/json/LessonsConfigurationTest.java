package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.BackendApplication;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LessonsConfigurationTest extends SharedPostgres {

  private final ChromeLessons chromeLessons;

  private LessonFolder folder;

  LessonsConfigurationTest(ChromeLessons chromeLessons) {
    this.chromeLessons = chromeLessons;
  }

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @Test
  void the_first_lessons_of_the_shipped_curriculum_are_the_chrome_lessons() {
    assertThat(chromeLessons.lessons())
        .hasSize(16)
        .first()
        .extracting(ChromeLesson::id)
        .isEqualTo("lesson-1");
  }

  @Test
  void the_application_does_not_start_without_a_lesson_the_curriculum_names() throws IOException {
    folder.delete("lesson-2.json");

    assertThatThrownBy(this::start).hasStackTraceContaining("lesson-2.json");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_an_unknown_field() throws IOException {
    folder.replace("lesson-2.json", "theme", "topic");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] is malformed")
        .hasStackTraceContaining("topic");
  }

  @Test
  void the_application_does_not_start_on_a_curriculum_with_an_unknown_field() throws IOException {
    folder.replace("curriculum.json", "keepGoing", "keepOn");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("keepOn");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_that_names_another_id() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2\"", "\"lesson-1\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] names lesson-1, not lesson-2");
  }

  @Test
  void the_application_does_not_start_when_no_lesson_is_chrome() throws IOException {
    folder.replace("curriculum.json", "\"chromeLessonCount\": 1", "\"chromeLessonCount\": 0");

    assertThatThrownBy(this::start).hasStackTraceContaining("there is no chrome lesson");
  }

  @Test
  void the_application_does_not_start_on_a_word_list_with_another_header() throws IOException {
    folder.replace("ngsl-1.2.csv", "Lemma,SFI Rank", "Lemma,Rank");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("ngsl-1.2.csv] is malformed")
        .hasStackTraceContaining("Lemma,Rank");
  }

  @Test
  void the_application_does_not_start_on_a_malformed_row_of_the_word_list() throws IOException {
    folder.replace("ngsl-1.2.csv", "school,146,68.05", "school,first,68.05");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("ngsl-1.2.csv] is malformed")
        .hasStackTraceContaining("school,first,68.05");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_word_the_lexicon_lacks() throws IOException {
    folder.replace("lesson-2.json", "lesson-2-1", "word-900");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] names word-900, which is not in the lexicon");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_no_word() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2-1\"", "");

    assertThatThrownBy(this::start).hasStackTraceContaining("lesson-2.json] is malformed");
  }

  @Test
  void the_application_does_not_start_on_a_rank_past_the_last_band() throws IOException {
    folder.replace("ngsl-1.2.csv", "plate,1705,", "plate,3001,");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("ngsl-1.2.csv] is malformed")
        .hasStackTraceContaining("plate ranks 3001, past the last band");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_no_lemma() throws IOException {
    folder.replace("words.json", "\"lemma\": \"plate\",", "");

    assertThatThrownBy(this::start).hasStackTraceContaining("words.json] is malformed");
  }

  private void start() {
    new SpringApplicationBuilder(BackendApplication.class)
        .run(
            "--server.port=0",
            "--mygame.lessons=" + folder.uri(),
            "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
            "--spring.datasource.username=" + POSTGRES.getUsername(),
            "--spring.datasource.password=" + POSTGRES.getPassword())
        .close();
  }
}
