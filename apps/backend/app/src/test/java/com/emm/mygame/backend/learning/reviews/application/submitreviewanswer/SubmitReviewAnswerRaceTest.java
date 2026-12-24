package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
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
class SubmitReviewAnswerRaceTest extends SharedPostgres {

  private static final Instant FAR_AHEAD = Instant.parse("2099-01-01T00:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private final MockMvcTester mvc;
  private final CardRepository cards;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  SubmitReviewAnswerRaceTest(
      MockMvcTester mvc,
      CardRepository cards,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.mvc = mvc;
    this.cards = cards;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void give_ana_a_due_recognition_and_two_devices() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), FAR_AHEAD);
    AccountRows.openSession(jdbc, TokenDigest.of("tablet-session"), FAR_AHEAD);
    var entered = new EnteredCard(Instant.parse("2026-11-10T09:00:00Z"));
    cards.saveAll(AccountRows.ANA, List.of(new HeldCard("word-48", entered)));
  }

  @Test
  void of_two_answers_at_once_the_second_finds_the_review_no_longer_due() {
    Race<MvcTestResult> race =
        race(
            transactions,
            jdbc,
            () -> assertThat(answerWith("phone-session")).hasStatus(200),
            () -> CompletableFuture.supplyAsync(() -> answerWith("tablet-session")));

    assertThat(race.second())
        .succeedsWithin(SECOND_ENDS_WITHIN)
        .satisfies(second ->
            assertThat(second)
                .hasStatus(409)
                .bodyJson()
                .isStrictlyEqualTo("{\"kind\":\"ReviewNotDue\"}"));
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(reviewsLogged()).isEqualTo(1);
  }

  private int reviewsLogged() {
    return jdbc.sql("select count(*) from review_log").query(Integer.class).single();
  }

  private MvcTestResult answerWith(String session) {
    return mvc.post()
        .uri("/reviews/word-48/answer")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session)
        .content("{\"answer\":\"b6c25682\"}")
        .exchange();
  }
}
