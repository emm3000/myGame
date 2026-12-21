package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.BackendApplication;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LessonsConfigurationTest extends SharedPostgres {

  private static final String LESSON_1 =
      """
      {"id": "lesson-1", "theme": "At home", "wordIds": ["door"]}
      """;
  private static final String LESSON_2 =
      """
      {"id": "lesson-2", "theme": "At work", "wordIds": ["desk"]}
      """;

  private final ChromeLessons chromeLessons;

  @TempDir private Path folder;

  LessonsConfigurationTest(ChromeLessons chromeLessons) {
    this.chromeLessons = chromeLessons;
  }

  @BeforeEach
  void writeTwoLessonsOfWhichOneIsChrome() throws IOException {
    write("curriculum.json", curriculumOf(1));
    write("lesson-1.json", LESSON_1);
    write("lesson-2.json", LESSON_2);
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
    Files.delete(folder.resolve("lesson-2.json"));

    assertThatThrownBy(this::start).hasStackTraceContaining("lesson-2.json");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_an_unknown_field() throws IOException {
    write("lesson-2.json", LESSON_2.replace("theme", "topic"));

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] is malformed")
        .hasStackTraceContaining("topic");
  }

  @Test
  void the_application_does_not_start_on_a_curriculum_with_an_unknown_field() throws IOException {
    write("curriculum.json", curriculumOf(1).replace("keepGoing", "keepOn"));

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("keepOn");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_that_names_another_id() throws IOException {
    write("lesson-2.json", LESSON_1);

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] names lesson-1, not lesson-2");
  }

  @Test
  void the_application_does_not_start_when_no_lesson_is_chrome() throws IOException {
    write("curriculum.json", curriculumOf(0));

    assertThatThrownBy(this::start).hasStackTraceContaining("there is no chrome lesson");
  }

  private static String curriculumOf(int chromeLessonCount) {
    return """
    {"chromeLessonCount": %d, "lessonIds": ["lesson-1", "lesson-2"], "keepGoing": {}}
    """
        .formatted(chromeLessonCount);
  }

  private void write(String name, String text) throws IOException {
    Files.writeString(folder.resolve(name), text);
  }

  private void start() {
    new SpringApplicationBuilder(BackendApplication.class)
        .run(
            "--server.port=0",
            "--mygame.lessons=" + folder.toUri(),
            "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
            "--spring.datasource.username=" + POSTGRES.getUsername(),
            "--spring.datasource.password=" + POSTGRES.getPassword())
        .close();
  }
}
