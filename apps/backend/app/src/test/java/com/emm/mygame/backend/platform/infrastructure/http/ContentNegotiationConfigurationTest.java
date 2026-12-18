package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class ContentNegotiationConfigurationTest extends SharedPostgres {

  private final MockMvcTester mvc;

  ContentNegotiationConfigurationTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @Test
  void get_health_answers_json_whatever_the_accept_header_asks() {
    assertThat(mvc.get().uri("/health").accept(MediaType.TEXT_PLAIN))
        .hasStatus(200)
        .hasContentType("application/json")
        .hasBodyTextEqualTo("{\"status\":\"ok\"}");
  }
}
