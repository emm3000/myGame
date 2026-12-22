package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TextsFileTest {

  private LessonFolder folder;

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          "title": "Home" | "title": "Home", "author": "mayor" | "author"
          "id": "text-1", | '' | id is missing
          "text-1" | "" | id is blank
          "fromLessonId": "lesson-1", | '' | fromLessonId is missing
          "lesson-1" | "" | fromLessonId is blank
          "title": "Home", | '' | title is missing
          "Home" | "" | title is blank
          "Home" | 1 | title
          ["This is my home."] | [] | a text needs a sentence
          ["This is my home."] | ["This is my home.", ""] | sentences holds a blank text
          ["This is my home."] | [null] | is null
          { "left": "leave" } | { "": "leave" } | homographs holds a blank text
          { "left": "leave" } | null | homographs" is null
          ["glass"] | [] | noCardSense is empty
          ["glass"] | ["Glass"] | noCardSense holds "Glass", not one lowercase word
          """)
  void the_lessons_are_not_read_from_a_text_out_of_shape(
      String found, String replacement, String refusal) throws IOException {
    folder.replace("texts.json", found, replacement);

    assertThatThrownBy(folder::read)
        .hasMessageContaining("texts.json] is malformed")
        .hasStackTraceContaining(refusal);
  }

  @Test
  void the_lessons_are_not_read_from_a_text_with_no_sentences() throws IOException {
    folder.replace("texts.json", ",\n    \"sentences\": [\"This is my home.\"]", "");

    assertThatThrownBy(folder::read)
        .hasMessageContaining("texts.json] is malformed")
        .hasStackTraceContaining("sentences is missing");
  }

  @Test
  void the_lessons_are_not_read_from_a_file_with_no_text() throws IOException {
    folder.write("texts.json", "[]");

    assertThatThrownBy(folder::read)
        .hasMessageContaining("texts.json] is malformed")
        .hasStackTraceContaining("there is no text");
  }

  @Test
  void the_lessons_are_not_read_without_the_texts() throws IOException {
    folder.delete("texts.json");

    assertThatThrownBy(folder::read).hasMessageContaining("texts.json");
  }
}
