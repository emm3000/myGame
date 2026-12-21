package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import tools.jackson.databind.json.JsonMapper;

@JsonTest
@Import(JsonMapperConfiguration.class)
class JsonMapperConfigurationTest {

  private static final String WITH_AN_UNKNOWN_FIELD = "{\"email\":\"ana@example.com\",\"age\":30}";

  private record RefusingRequest(String email) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record AcceptingRequest(String email) {}

  private final JsonMapper mapper;

  JsonMapperConfigurationTest(JsonMapper mapper) {
    this.mapper = mapper;
  }

  @Test
  void a_request_type_refuses_an_unknown_field() {
    assertThatThrownBy(() -> mapper.readValue(WITH_AN_UNKNOWN_FIELD, RefusingRequest.class))
        .isInstanceOf(UnrecognizedPropertyException.class);
  }

  @Test
  void a_request_type_that_ignores_unknown_fields_accepts_one() {
    assertThat(mapper.readValue(WITH_AN_UNKNOWN_FIELD, AcceptingRequest.class))
        .isEqualTo(new AcceptingRequest("ana@example.com"));
  }
}
