package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class ServletErrorControllerTest {

  private final MockMvcTester mvc;

  ServletErrorControllerTest(MockMvcTester mvc) {
    this.mvc = mvc;
  }

  @Test
  void a_server_failure_the_container_forwards_answers_500_with_no_body() {
    assertThat(mvc.get().uri("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
        .hasStatus(500)
        .hasBodyTextEqualTo("")
        .headers()
        .doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }
}
