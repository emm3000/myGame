package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.feedback.infrastructure.ai.SentenceFeedbackStub;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class AskSentenceFeedbackControllerTest extends SharedPostgres {

  private static final String SPRING_WEB = "org.springframework.web";
  private static final Duration LONGEST_REFUSAL = Duration.ofSeconds(5);
  private static final String CORRECTED =
      """
      {"kind":"corrected","correction":"My privateCorrection.","modelId":"openai/gpt-oss-120b",\
      "promptId":"sentence-feedback-1","servedModel":"gpt-oss-0805","promptTokens":380,\
      "cachedTokens":256,"completionTokens":64}\
      """;

  private static SentenceFeedbackStub stub;

  private final JdbcClient jdbc;
  private final LoggingSystem logging;
  private final int port;

  AskSentenceFeedbackControllerTest(
      JdbcClient jdbc, LoggingSystem logging, @LocalServerPort int port) {
    this.jdbc = jdbc;
    this.logging = logging;
    this.port = port;
  }

  @BeforeAll
  static void start_the_stub() throws IOException {
    stub = new SentenceFeedbackStub();
  }

  @AfterAll
  static void close_the_stub() {
    stub.close();
  }

  @DynamicPropertySource
  static void ask_the_stub(DynamicPropertyRegistry registry) {
    registry.add("AI_SERVICE_URL", () -> stub.url());
  }

  @BeforeEach
  void write_springs_web_debug_lines() {
    logging.setLogLevel(SPRING_WEB, LogLevel.DEBUG);
  }

  @AfterEach
  void write_springs_web_lines_as_before() {
    logging.setLogLevel(SPRING_WEB, null);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(
        jdbc, TokenDigest.of("phone-session"), Instant.parse("2099-01-01T00:00:00Z"));
    stub.answerWith(200, CORRECTED);
  }

  @Test
  void the_answer_of_the_service_is_the_answer_of_the_route() throws Exception {
    HttpResponse<String> answer = ask("My privateSentence.");

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(answer.body())
        .isEqualTo("{\"kind\":\"corrected\",\"correction\":\"My privateCorrection.\"}");
  }

  @Test
  void the_same_sentence_is_answered_again_with_no_second_call() throws Exception {
    int callsBefore = stub.calls().size();
    HttpResponse<String> first = ask("My privateSentence.");

    HttpResponse<String> second = ask("my  privatesentence .");

    assertThat(second.statusCode()).isEqualTo(200);
    assertThat(second.body()).isEqualTo(first.body());
    assertThat(stub.calls()).hasSize(callsBefore + 1);
  }

  @Test
  void a_sentence_the_service_failed_on_is_stored_with_the_name_of_the_failure() throws Exception {
    stub.answerWith(503, "{\"failure\":\"KeyMissing\"}");

    HttpResponse<String> answer = ask("My privateSentence.");

    assertThat(answer.statusCode()).isEqualTo(503);
    assertThat(storedFailures()).containsExactly("KeyMissing");
  }

  @Test
  void a_failure_of_the_service_is_logged_by_its_name(CapturedOutput output) throws Exception {
    stub.answerWith(503, "{\"failure\":\"KeyMissing\"}");

    ask("My privateSentence.");

    assertThat(output)
        .contains("sentence feedback failed: KeyMissing")
        .doesNotContainIgnoringCase("privateSentence");
  }

  @Test
  void an_answer_is_in_no_log_line_with_its_sentence_or_its_word(CapturedOutput output)
      throws Exception {
    ask("My privateSentence.");

    assertThat(output)
        .contains("Read \"application/json", "Writing [AskSentenceFeedbackResponse")
        .doesNotContainIgnoringCase("privateSentence")
        .doesNotContain("privateCorrection", "lesson-1-1");
  }

  @Test
  void a_refused_sentence_is_in_no_log_line(CapturedOutput output) throws Exception {
    HttpResponse<String> answer = ask("My privateSentence.".repeat(20));

    assertThat(answer.statusCode()).isEqualTo(422);
    assertThat(output).doesNotContainIgnoringCase("privateSentence");
  }

  @Test
  void a_sentence_of_four_million_characters_is_refused_as_too_long() {
    HttpResponse<String> answer =
        assertTimeoutPreemptively(LONGEST_REFUSAL, () -> ask("a ".repeat(2_000_000)));

    assertThat(answer.statusCode()).isEqualTo(422);
    assertThat(answer.body())
        .isEqualTo("{\"kind\":\"OwnSentenceRefused\",\"params\":{\"fault\":\"tooLong\"}}");
  }

  private List<String> storedFailures() {
    return jdbc.sql("select failure from sentence_feedback_requests").query(String.class).list();
  }

  private HttpResponse<String> ask(String sentence) throws Exception {
    return RealPort.send(
        RealPort.request(port, "/sentence-feedback")
            .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
            .POST(
                HttpRequest.BodyPublishers.ofString(
                    "{\"wordId\":\"lesson-1-1\",\"sentence\":\"" + sentence + "\"}"))
            .build());
  }
}
