package com.emm.mygame.backend.learning.reviews.application.submitsentencegrade;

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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class SubmitSentenceGradeRaceTest extends SharedPostgres {

  private static final Instant FAR_AHEAD = Instant.parse("2099-01-01T00:00:00Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private final MockMvcTester mvc;
  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  SubmitSentenceGradeRaceTest(
      MockMvcTester mvc,
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.mvc = mvc;
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void give_ana_a_sentence_that_waits_and_two_devices() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), FAR_AHEAD);
    AccountRows.openSession(jdbc, TokenDigest.of("tablet-session"), FAR_AHEAD);
    var memory = new RecalledMemory(7, 5, REVIEWED_AT, MemoryRating.GOOD);
    var written = new CardInReview(REVIEWED_AT, memory, false);
    cards.saveAll(AccountRows.ANA, List.of(new HeldCard("word-32", written)));
    var waiting = new PendingReview(false, "This is my ____.", null, "This my glass");
    pendingReviews.saveAll(AccountRows.ANA, Map.of("word-32", waiting));
  }

  @Test
  void of_two_grades_at_once_the_second_finds_the_review_no_longer_due() {
    Race<MvcTestResult> race =
        race(
            transactions,
            jdbc,
            () -> assertThat(gradeWith("phone-session", "close")).hasStatus(200),
            () -> CompletableFuture.supplyAsync(() -> gradeWith("tablet-session", "missed")));

    assertThat(race.second())
        .succeedsWithin(SECOND_ENDS_WITHIN)
        .satisfies(second ->
            assertThat(second)
                .hasStatus(409)
                .bodyJson()
                .isStrictlyEqualTo("{\"kind\":\"ReviewNotDue\"}"));
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(gradesLogged()).containsExactly("close");
  }

  private List<String> gradesLogged() {
    return jdbc.sql("select sentence_grade from review_log").query(String.class).list();
  }

  private MvcTestResult gradeWith(String session, String grade) {
    return mvc.post()
        .uri("/reviews/word-32/grade")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session)
        .content("{\"grade\":\"" + grade + "\"}")
        .exchange();
  }
}
