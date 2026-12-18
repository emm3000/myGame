package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import(FailingHandlerTest.FailingController.class)
class FailingHandlerTest {

  private final MockMvcTester mvc;

  FailingHandlerTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @Test
  void a_handler_that_throws_answers_500_with_no_body() {
    assertThat(mvc.get().uri("/fails"))
        .hasStatus(500)
        .hasBodyTextEqualTo("")
        .headers()
        .doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }

  @RestController
  static class FailingController {

    @GetMapping("/fails")
    String fail() {
      throw new IllegalStateException("a handler failed");
    }
  }
}
