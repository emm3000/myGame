package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;
import com.emm.mygame.backend.platform.infrastructure.http.JsonMapperConfiguration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class SubmitSentenceGradeRequestTest {

  private static final JsonMapper JSON = strictJson();

  @ParameterizedTest
  @CsvSource({"close, CLOSE", "missed, MISSED"})
  void a_grade_is_read_from_its_word(String word, SentenceGrade grade) {
    var request = JSON.readValue("{\"grade\":\"" + word + "\"}", SubmitSentenceGradeRequest.class);

    assertThat(request.grade().toGrade()).isEqualTo(grade);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "\"good\"",
        "\"CLOSE\"",
        "\" close\"",
        "\"\"",
        "\"0\"",
        "0",
        "true",
        "[\"close\"]"
      })
  void anything_but_the_word_of_a_grade_is_refused(String grade) {
    assertThatThrownBy(
            () -> JSON.readValue("{\"grade\":" + grade + "}", SubmitSentenceGradeRequest.class))
        .isInstanceOf(JacksonException.class);
  }

  private static JsonMapper strictJson() {
    JsonMapper.Builder builder = JsonMapper.builder();
    new JsonMapperConfiguration().strictJson().customize(builder);
    return builder.build();
  }
}
