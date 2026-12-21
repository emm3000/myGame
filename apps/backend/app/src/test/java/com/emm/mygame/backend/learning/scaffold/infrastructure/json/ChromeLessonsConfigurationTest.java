package com.emm.mygame.backend.learning.scaffold.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.BackendApplication;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ChromeLessonsConfigurationTest extends SharedPostgres {

  private final ChromeLessons chromeLessons;

  ChromeLessonsConfigurationTest(ChromeLessons chromeLessons) {
    this.chromeLessons = chromeLessons;
  }

  @Test
  void the_application_reads_the_shipped_chrome_lessons() {
    assertThat(chromeLessons.lessons()).hasSize(16);
  }

  @Test
  void the_application_does_not_start_without_its_chrome_lessons_file() {
    assertThatThrownBy(() -> start("classpath:no-such-chrome-lessons.json"))
        .hasStackTraceContaining("no-such-chrome-lessons.json");
  }

  @Test
  void the_application_does_not_start_when_the_file_holds_no_lesson(@TempDir Path folder)
      throws IOException {
    Path emptyList = Files.writeString(folder.resolve("empty.json"), "[]");

    assertThatThrownBy(() -> start(emptyList.toUri().toString()))
        .hasStackTraceContaining("there is no chrome lesson");
  }

  private static void start(String chromeLessonsFile) {
    new SpringApplicationBuilder(BackendApplication.class)
        .run(
            "--server.port=0",
            "--mygame.chrome-lessons=" + chromeLessonsFile,
            "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
            "--spring.datasource.username=" + POSTGRES.getUsername(),
            "--spring.datasource.password=" + POSTGRES.getPassword())
        .close();
  }
}
