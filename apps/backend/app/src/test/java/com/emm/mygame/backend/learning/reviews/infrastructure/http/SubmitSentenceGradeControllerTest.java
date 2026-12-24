package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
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
class SubmitSentenceGradeControllerTest extends SharedPostgres {

  private static final String SPRING_WEB = "org.springframework.web";
  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final String WRITTEN = "word-32";
  private static final String TYPED = "This my privateSentence";

  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final JdbcClient jdbc;
  private final LoggingSystem logging;
  private final int port;

  SubmitSentenceGradeControllerTest(
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      JdbcClient jdbc,
      LoggingSystem logging,
      @LocalServerPort int port) {
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.jdbc = jdbc;
    this.logging = logging;
    this.port = port;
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
  void give_ana_a_sentence_that_waits() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(
        jdbc, TokenDigest.of("phone-session"), Instant.parse("2099-01-01T00:00:00Z"));
    var memory = new RecalledMemory(7, 5, ENTERED_AT, MemoryRating.GOOD);
    cards.saveAll(
        AccountRows.ANA,
        List.of(new HeldCard(WRITTEN, new CardInReview(ENTERED_AT, memory, false))));
    pendingReviews.saveAll(
        AccountRows.ANA,
        Map.of(WRITTEN, new PendingReview(false, "This is my ____.", null, TYPED)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"close", "missed"})
  void the_waiting_sentence_is_logged_with_its_grade(String grade) throws Exception {
    HttpResponse<String> answer = grade("{\"grade\":\"" + grade + "\"}");

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(loggedGrades()).containsExactly(TYPED + "|" + grade);
  }

  @Test
  void a_graded_sentence_no_longer_waits() throws Exception {
    grade("{\"grade\":\"close\"}");

    assertThat(pendingReviews.find(AccountRows.ANA, WRITTEN)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"grade\":\"good\"}",
        "{\"grade\":0}",
        "{\"grade\":null}",
        "{}",
        "{\"grade\":\"close\",\"answer\":\"This is my glass.\"}"
      })
  void a_malformed_grade_rates_nothing(String body) throws Exception {
    List<HeldCard> before = cards.findCards(AccountRows.ANA);

    HttpResponse<String> answer = grade(body);

    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(cards.findCards(AccountRows.ANA)).isEqualTo(before);
    assertThat(loggedGrades()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"close", "missed"})
  void a_grade_is_in_no_log_line_with_its_word_or_its_sentence(String grade, CapturedOutput output)
      throws Exception {
    HttpResponse<String> answer = grade("{\"grade\":\"" + grade + "\"}");

    assertThat(answer.body()).contains("glass", "vaso");
    assertThat(output)
        .contains("Writing [SubmitSentenceGradeResponse")
        .doesNotContain("glass", "vaso", "privateSentence");
  }

  private List<String> loggedGrades() {
    return jdbc.sql("select answer || '|' || sentence_grade from review_log")
        .query(String.class)
        .list();
  }

  private HttpResponse<String> grade(String body) throws Exception {
    return RealPort.send(
        RealPort.request(port, "/reviews/" + WRITTEN + "/grade")
            .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build());
  }
}
