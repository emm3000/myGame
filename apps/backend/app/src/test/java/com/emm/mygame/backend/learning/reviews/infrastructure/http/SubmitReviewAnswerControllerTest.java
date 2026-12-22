package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "mygame.lessons=classpath:record-lessons/")
@ExtendWith(OutputCaptureExtension.class)
class SubmitReviewAnswerControllerTest extends SharedPostgres {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final String RECOGNIZED = "word-48";
  private static final String RECALLED = "word-38";
  private static final String WRITTEN = "word-32";
  private static final String SHOWN_FRAME = "Come home for ____";
  private static final String WRITTEN_FRAME = "This is my ____.";

  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final JdbcClient jdbc;
  private final int port;

  SubmitReviewAnswerControllerTest(
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      JdbcClient jdbc,
      @LocalServerPort int port) {
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.jdbc = jdbc;
    this.port = port;
  }

  @BeforeEach
  void give_ana_a_due_review_of_each_format() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(
        jdbc, TokenDigest.of("phone-session"), Instant.parse("2099-01-01T00:00:00Z"));
    cards.saveAll(
        AccountRows.ANA,
        List.of(
            new HeldCard(RECOGNIZED, new EnteredCard(ENTERED_AT)),
            new HeldCard(RECALLED, reviewed(1)),
            new HeldCard(WRITTEN, reviewed(7))));
  }

  @Test
  void a_choice_is_logged_as_it_was_sent() throws Exception {
    HttpResponse<String> answer = answer(RECOGNIZED, "{\"answer\":\"b6c25682\"}");

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(loggedAnswers()).containsExactly("b6c25682");
  }

  @ParameterizedTest
  @ValueSource(strings = {RECOGNIZED, WRITTEN})
  void a_refused_answer_rates_nothing(String wordId) throws Exception {
    List<HeldCard> before = cards.findCards(AccountRows.ANA);

    HttpResponse<String> answer = answer(wordId, "{\"answer\":\"privateAnswer\"}");

    assertThat(answer.statusCode()).isEqualTo(409);
    assertThat(cards.findCards(AccountRows.ANA)).isEqualTo(before);
    assertThat(loggedAnswers()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      quoteCharacter = '`',
      value = {
        RECOGNIZED + ", 409, {\"answer\":\"privateAnswer\"}",
        WRITTEN + ", 409, {\"answer\":\"privateAnswer\"}",
        RECOGNIZED + ", 400, {\"answer\":privateAnswer}",
        RECOGNIZED + ", 400, {\"privateAnswer\":1}",
        RECOGNIZED + ", 400, {\"answer\":987654321}"
      })
  void a_refused_answer_is_in_no_log_line(
      String wordId, int status, String body, CapturedOutput output) throws Exception {
    HttpResponse<String> answer = answer(wordId, body);

    assertThat(output).doesNotContain("privateAnswer", "987654321");
    assertThat(answer.statusCode()).isEqualTo(status);
  }

  @Test
  void a_near_miss_is_stored_beside_the_frame_and_the_hint() throws Exception {
    pendingReviews.saveAll(
        AccountRows.ANA, Map.of(RECALLED, new PendingReview(true, SHOWN_FRAME, null, null)));

    HttpResponse<String> answer = answer(RECALLED, "{\"answer\":\"dinnre\"}");

    assertThat(answer.body()).isEqualTo("{\"verdict\":{\"kind\":\"nearMiss\"}}");
    assertThat(pendingReviews.find(AccountRows.ANA, RECALLED))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(new PendingReview(true, SHOWN_FRAME, "dinnre", null));
  }

  @Test
  void a_near_miss_rates_nothing() throws Exception {
    List<HeldCard> before = cards.findCards(AccountRows.ANA);

    answer(RECALLED, "{\"answer\":\"dinnre\"}");

    assertThat(cards.findCards(AccountRows.ANA)).isEqualTo(before);
    assertThat(loggedAnswers()).isEmpty();
  }

  @Test
  void a_near_miss_is_in_no_log_line(CapturedOutput output) throws Exception {
    HttpResponse<String> answer = answer(RECALLED, "{\"answer\":\"dinnre\"}");

    assertThat(output).doesNotContain("dinnre");
    assertThat(answer.statusCode()).isEqualTo(200);
  }

  @Test
  void a_different_sentence_is_stored_beside_the_frame_and_the_hint() throws Exception {
    showWrittenFrame();

    HttpResponse<String> answer = answer(WRITTEN, "{\"answer\":\"This my glass\"}");

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(pendingReviews.find(AccountRows.ANA, WRITTEN))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(new PendingReview(true, WRITTEN_FRAME, null, "This my glass"));
  }

  @Test
  void a_different_sentence_rates_nothing() throws Exception {
    showWrittenFrame();
    List<HeldCard> before = cards.findCards(AccountRows.ANA);

    answer(WRITTEN, "{\"answer\":\"This my glass\"}");

    assertThat(cards.findCards(AccountRows.ANA)).isEqualTo(before);
    assertThat(loggedAnswers()).isEmpty();
  }

  @Test
  void a_different_sentence_is_in_no_log_line(CapturedOutput output) throws Exception {
    showWrittenFrame();

    HttpResponse<String> answer = answer(WRITTEN, "{\"answer\":\"privateAnswer\"}");

    assertThat(output).doesNotContain("privateAnswer");
    assertThat(answer.statusCode()).isEqualTo(200);
  }

  @Test
  void the_sentence_of_the_frame_no_longer_waits() throws Exception {
    showWrittenFrame();

    HttpResponse<String> answer = answer(WRITTEN, "{\"answer\":\"this is my glass\"}");

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(loggedAnswers()).containsExactly("this is my glass");
    assertThat(pendingReviews.find(AccountRows.ANA, WRITTEN)).isEmpty();
  }

  @Test
  void an_answer_over_100_characters_is_in_no_log_line(CapturedOutput output) throws Exception {
    HttpResponse<String> answer =
        answer(RECOGNIZED, "{\"answer\":\"" + "privateAnswer".repeat(8) + "\"}");

    assertThat(output).doesNotContain("privateAnswer");
    assertThat(answer.statusCode()).isEqualTo(400);
  }

  private void showWrittenFrame() {
    pendingReviews.saveAll(
        AccountRows.ANA, Map.of(WRITTEN, new PendingReview(true, WRITTEN_FRAME, null, null)));
  }

  private static CardInReview reviewed(double stability) {
    var memory = new RecalledMemory(stability, 5, ENTERED_AT, MemoryRating.GOOD);
    return new CardInReview(ENTERED_AT, memory, false);
  }

  private List<String> loggedAnswers() {
    return jdbc.sql("select answer from review_log").query(String.class).list();
  }

  private HttpResponse<String> answer(String wordId, String body) throws Exception {
    return RealPort.send(
        RealPort.request(port, "/reviews/" + wordId + "/answer")
            .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build());
  }
}
