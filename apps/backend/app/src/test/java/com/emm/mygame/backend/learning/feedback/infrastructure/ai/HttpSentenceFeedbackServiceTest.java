package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackService;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackServiceContractTest;
import com.emm.mygame.backend.learning.feedback.domain.UnclearSentence;
import com.emm.mygame.backend.platform.infrastructure.http.JsonMapperConfiguration;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(OutputCaptureExtension.class)
class HttpSentenceFeedbackServiceTest extends SentenceFeedbackServiceContractTest {

  private static final String TOKEN = "madeuptoken";
  private static final Duration LONG_WAIT = Duration.ofSeconds(5);
  private static final String NATURAL = answerBody("\"natural\"", "null");

  private static final Duration SHORT_WAIT = Duration.ofMillis(300);
  private static final Duration LONGEST_TEST = Duration.ofSeconds(5);

  private SentenceFeedbackStub stub;

  @BeforeEach
  void startTheStub() throws IOException {
    stub = new SentenceFeedbackStub();
  }

  @AfterEach
  void closeTheStub() {
    stub.close();
  }

  @Override
  protected SentenceFeedbackService serviceThatEndsWith(FeedbackEnd end) {
    switch (end) {
      case FeedbackFailure failure ->
          stub.answerWith(503, "{\"failure\":\"" + failure.name() + "\"}");
      case FeedbackAnswer answer -> stub.answerWith(200, bodyFor(answer.feedback()));
    }
    return serviceAt(stub.url(), LONG_WAIT);
  }

  @Test
  void posts_to_the_path_of_the_sentence_feedback() {
    SentenceFeedbackStub.Call call = callOfOneAsk();

    assertThat(call.method() + " " + call.path()).isEqualTo("POST /sentence-feedback");
  }

  @Test
  void sends_the_sentence_alone() {
    assertThat(callOfOneAsk().body()).isEqualTo("{\"sentence\":\"I go home.\"}");
  }

  @Test
  void sends_the_token_as_a_bearer() {
    assertThat(callOfOneAsk().authorization()).isEqualTo("Bearer " + TOKEN);
  }

  @Test
  void asks_for_no_upgrade_to_http_2() {
    assertThat(callOfOneAsk().upgrade()).isNull();
  }

  @Test
  void asks_the_service_once() {
    endOf(200, NATURAL);

    assertThat(stub.calls()).hasSize(1);
  }

  @Test
  void ignores_a_field_the_answer_does_not_need() {
    assertThat(endOf(200, NATURAL.replace("{", "{\"added\":1,")))
        .isInstanceOf(FeedbackAnswer.class);
  }

  @ParameterizedTest
  @MethodSource("answersOffTheSchema")
  void fails_an_answer_that_breaks_the_schema_as_off_the_schema(String body) {
    assertThat(endOf(200, body)).isEqualTo(new FeedbackFailure("OffSchema"));
  }

  static Stream<String> answersOffTheSchema() {
    return Stream.of(
        "null",
        "[]",
        "{}",
        answerBody("\"corrected\"", "null"),
        answerBody("\"corrected\"", "\"\""),
        answerBody("\"natural\"", "\"I am going home.\""),
        answerBody("\"wonderful\"", "null"),
        answerBody("null", "null"),
        NATURAL.replace("\"correction\":null,", ""),
        NATURAL.replace("\"sentence-feedback-1\"", "\"\""),
        NATURAL.replace("\"gpt-oss-0805\"", "null"),
        NATURAL.replace("380", "-1"),
        NATURAL.replace("380", "-9000000000"),
        NATURAL.replace("380", "9000000000"),
        NATURAL.replace("380", "99999999999999999999999"),
        NATURAL.replace("380", "1.5"),
        NATURAL.replace("380", "\"380\""),
        NATURAL.replace("380", "null"),
        NATURAL.replace("\"promptTokens\":380,", ""));
  }

  @ParameterizedTest
  @ValueSource(ints = {200, 503})
  void fails_a_body_that_is_not_json_as_unreachable(int status) {
    assertThat(List.of("", "<html>", "{\"kind\":", "{} {}"))
        .allSatisfy(
            body -> assertThat(endOf(status, body)).isEqualTo(new FeedbackFailure("Unreachable")));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "null",
        "{}",
        "{\"failure\":null}",
        "{\"failure\":\"\"}",
        "{\"failure\":7}",
        "{\"failure\":\"a long story\"}",
        "{\"failure\":\"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\"}"
      })
  void fails_a_503_that_names_no_failure_as_unavailable(String body) {
    assertThat(endOf(503, body)).isEqualTo(new FeedbackFailure("Unavailable"));
  }

  @Test
  void ignores_a_field_beside_the_failure_a_503_names() {
    assertThat(endOf(503, "{\"added\":1,\"failure\":\"KeyMissing\"}"))
        .isEqualTo(new FeedbackFailure("KeyMissing"));
  }

  @ParameterizedTest
  @CsvSource({
    "401, Unauthorized",
    "422, SentenceRefused",
    "500, UnexpectedStatus",
    "204, UnexpectedStatus",
    "302, UnexpectedStatus"
  })
  void fails_every_other_status_by_its_name(int status, String failure) {
    assertThat(endOf(status, "")).isEqualTo(new FeedbackFailure(failure));
  }

  @Test
  void fails_a_service_no_one_answers_at_as_unreachable() {
    SentenceFeedbackService nobody = serviceAt(URI.create("http://127.0.0.1:1"), LONG_WAIT);

    assertThat(nobody.ask(SENTENCE)).isEqualTo(new FeedbackFailure("Unreachable"));
  }

  @Test
  void fails_a_service_that_holds_its_answer_past_the_wait_as_timed_out() {
    stub.holdTheAnswer();

    assertTimedOut(stub.url());
  }

  @Test
  void fails_a_service_that_holds_the_body_open_after_the_headers_as_timed_out() {
    stub.holdTheBody();

    assertTimedOut(stub.url());
  }

  @Test
  void hangs_up_on_a_service_that_held_the_body_past_the_wait() throws Exception {
    try (var listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        ExecutorService server = Executors.newVirtualThreadPerTaskExecutor()) {
      Future<Boolean> hungUp = server.submit(() -> holdsTheBodyUntilTheClientHangsUp(listener));

      assertTimedOut(URI.create("http://127.0.0.1:" + listener.getLocalPort()));

      assertThat(hungUp.get(LONGEST_TEST.toMillis(), TimeUnit.MILLISECONDS)).isTrue();
    }
  }

  @Test
  void stops_waiting_and_stays_interrupted_when_its_thread_is_interrupted() {
    stub.holdTheAnswer();
    SentenceFeedbackService service = serviceAt(stub.url(), LONG_WAIT);

    Thread.currentThread().interrupt();
    FeedbackEnd end = service.ask(SENTENCE);

    assertThat(Thread.interrupted()).isTrue();
    assertThat(end).isEqualTo(new FeedbackFailure("Unreachable"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"Townhall", TOKEN})
  void logs_neither_the_sentence_nor_the_token_a_broken_body_repeats(
      String repeated, CapturedOutput output) {
    stub.answerWith(200, repeated);

    FeedbackEnd end = serviceAt(stub.url(), LONG_WAIT).ask(OwnSentence.of("Townhall"));

    assertThat(end).isEqualTo(new FeedbackFailure("Unreachable"));
    assertThat(output).doesNotContain("Townhall").doesNotContain(TOKEN);
  }

  @Test
  void says_no_text_of_the_learner_when_a_request_or_an_answer_is_printed() {
    var request = new SentenceFeedbackRequest("My private sentence");
    var answer = new ServiceAnswer("corrected", "My private correction", "m", "p", "s", 1, 0, 1);

    assertThat(request + " " + answer).doesNotContain("My private");
  }

  private SentenceFeedbackStub.Call callOfOneAsk() {
    endOf(200, NATURAL);
    return stub.calls().getFirst();
  }

  private FeedbackEnd endOf(int status, String body) {
    stub.answerWith(status, body);
    return serviceAt(stub.url(), LONG_WAIT).ask(SENTENCE);
  }

  private static void assertTimedOut(URI url) {
    FeedbackEnd end =
        assertTimeoutPreemptively(LONGEST_TEST, () -> serviceAt(url, SHORT_WAIT).ask(SENTENCE));

    assertThat(end).isEqualTo(new FeedbackFailure("TimedOut"));
  }

  private static boolean holdsTheBodyUntilTheClientHangsUp(ServerSocket listener)
      throws IOException {
    listener.setSoTimeout((int) LONGEST_TEST.toMillis());
    try (Socket client = listener.accept()) {
      client.setSoTimeout((int) LONGEST_TEST.toMillis());
      client
          .getOutputStream()
          .write(
              "HTTP/1.1 200 OK\r\nContent-Length: 9\r\n\r\n{".getBytes(StandardCharsets.US_ASCII));
      return hasEnded(client.getInputStream());
    }
  }

  private static boolean hasEnded(InputStream request) throws IOException {
    try {
      request.skipNBytes(Long.MAX_VALUE);
      return false;
    } catch (EOFException hungUp) {
      return true;
    }
  }

  private static SentenceFeedbackService serviceAt(URI url, Duration wait) {
    return AiServiceConfiguration.serviceAt(url, TOKEN, wait, strictMapper());
  }

  private static String bodyFor(SentenceFeedback feedback) {
    return switch (feedback) {
      case NaturalSentence _ -> NATURAL;
      case CorrectedSentence corrected ->
          answerBody("\"corrected\"", "\"" + corrected.correction() + "\"");
      case UnclearSentence _ -> answerBody("\"unclear\"", "null");
    };
  }

  private static String answerBody(String kind, String correction) {
    return """
    {"kind":%s,"correction":%s,"modelId":"openai/gpt-oss-120b","promptId":"sentence-feedback-1",\
    "servedModel":"gpt-oss-0805","promptTokens":380,"cachedTokens":256,"completionTokens":64}\
    """
        .formatted(kind, correction);
  }

  private static JsonMapper strictMapper() {
    JsonMapper.Builder builder = JsonMapper.builder();
    new JsonMapperConfiguration().strictJson().customize(builder);
    return builder.build();
  }
}
