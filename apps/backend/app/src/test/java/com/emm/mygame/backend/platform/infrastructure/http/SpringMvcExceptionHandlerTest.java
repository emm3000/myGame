package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(FailingController.class)
class SpringMvcExceptionHandlerTest {

  private final MockMvcTester mvc;

  SpringMvcExceptionHandlerTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @Test
  void an_unknown_path_answers_404_text_plain_404_not_found() {
    assertThat(mvc.get().uri("/nowhere"))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @Test
  void a_known_path_asked_with_another_method_answers_as_an_unknown_one() {
    assertThat(mvc.post().uri("/health"))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @Test
  void options_on_a_known_path_answers_as_an_unknown_one() {
    assertThat(mvc.options().uri("/health"))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @Test
  void a_handler_that_throws_answers_500_with_no_body() {
    assertThat(mvc.get().uri("/fails"))
        .hasStatus(500)
        .hasBodyTextEqualTo("")
        .headers()
        .doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }
}
