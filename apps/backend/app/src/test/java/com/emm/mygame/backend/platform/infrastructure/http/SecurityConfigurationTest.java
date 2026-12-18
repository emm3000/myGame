package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.BackendApplication;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(RefusingFilter.class)
@ExtendWith(OutputCaptureExtension.class)
class SecurityConfigurationTest {

  private final MockMvcTester mvc;
  private final int port;

  SecurityConfigurationTest(MockMvcTester mvc, @LocalServerPort int port) {
    this.mvc = mvc;
    this.port = port;
  }

  @Test
  void a_post_without_a_csrf_token_answers_404_not_403() {
    assertThat(mvc.post().uri("/health"))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/login", "/logout"})
  void no_login_or_logout_page_is_served(String path) {
    assertThat(mvc.get().uri(path))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @Test
  void basic_credentials_are_ignored() {
    assertThat(
            mvc.get()
                .uri("/health")
                .headers(headers -> headers.setBasicAuth("nobody", "no password")))
        .hasStatus(200)
        .hasBodyTextEqualTo("{\"status\":\"ok\"}");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/health",
        "/nowhere",
        "/login",
        RefusingFilter.SIGNED_OUT,
        RefusingFilter.FORBIDDEN
      })
  void no_answer_sets_a_cookie(String path) throws Exception {
    HttpResponse<String> answer = RealPort.send(RealPort.request(port, path).build());

    assertThat(answer.headers().allValues(HttpHeaders.SET_COOKIE)).isEmpty();
  }

  @Test
  void a_request_refused_for_want_of_a_session_answers_401_with_no_body() throws Exception {
    assertRefusedWithNoBody(RefusingFilter.SIGNED_OUT, 401);
  }

  @Test
  void a_request_its_player_may_not_make_answers_403_with_no_body() throws Exception {
    assertRefusedWithNoBody(RefusingFilter.FORBIDDEN, 403);
  }

  @Test
  void a_player_held_in_the_servlet_session_is_ignored() {
    SecurityContext signedIn = new SecurityContextImpl(RefusingFilter.player());

    assertThat(
            mvc.get()
                .uri(RefusingFilter.SIGNED_OUT)
                .sessionAttr(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, signedIn))
        .hasStatus(401);
  }

  @Test
  void a_method_the_firewall_rejects_answers_as_an_unknown_path() throws Exception {
    HttpRequest propfind =
        RealPort.request(port, "/health")
            .method("PROPFIND", HttpRequest.BodyPublishers.noBody())
            .build();

    RealPort.assertAnswersNotFound(RealPort.send(propfind));
  }

  @Test
  void a_path_the_firewall_rejects_answers_as_an_unknown_path() throws Exception {
    RealPort.assertAnswersNotFound(RealPort.send(RealPort.request(port, "/health;a=b").build()));
  }

  @Test
  void the_application_starts_with_no_generated_password(CapturedOutput output) {
    try (ConfigurableApplicationContext started =
        SpringApplication.run(BackendApplication.class, "--server.port=0")) {
      assertThat(started.isRunning()).isTrue();
    }

    assertThat(output)
        .contains("Tomcat started on port")
        .doesNotContain("Using generated security password");
  }

  private void assertRefusedWithNoBody(String path, int status) throws Exception {
    HttpResponse<String> answer = RealPort.send(RealPort.request(port, path).build());

    assertThat(answer.statusCode()).isEqualTo(status);
    assertThat(answer.body()).isEmpty();
    assertThat(answer.headers().firstValue(HttpHeaders.CONTENT_TYPE)).isEmpty();
  }
}
