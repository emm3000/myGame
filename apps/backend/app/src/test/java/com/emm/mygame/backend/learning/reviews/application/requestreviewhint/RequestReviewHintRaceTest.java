package com.emm.mygame.backend.learning.reviews.application.requestreviewhint;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class RequestReviewHintRaceTest extends SharedPostgres {

  private static final Instant FAR_AHEAD = Instant.parse("2099-01-01T00:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  RequestReviewHintRaceTest(
      MockMvcTester mvc, JdbcClient jdbc, TransactionOperations transactions) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void give_ana_a_due_recall_and_two_devices() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), FAR_AHEAD);
    AccountRows.openSession(jdbc, TokenDigest.of("tablet-session"), FAR_AHEAD);
    jdbc.sql(
            """
            insert into cards
              (player_id, word_id, state, stability, difficulty, last_review_at, last_rating,
               entered_at)
            values
              (?, 'word-38', 'review', 1, 5, '2026-12-01T08:00:00Z', 'good', '2026-12-01T08:00:00Z')
            """)
        .param(AccountRows.ANA.value())
        .update();
  }

  @Test
  void of_two_hints_at_once_the_second_waits_for_the_first_and_one_row_is_stored() {
    Race<Integer> race =
        race(
            transactions,
            () -> assertThat(statusOfHintWith("phone-session")).isEqualTo(200),
            () -> CompletableFuture.supplyAsync(() -> statusOfHintWith("tablet-session")));

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN).isEqualTo(200);
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(hintsStored()).isEqualTo(1);
  }

  private int hintsStored() {
    return jdbc.sql("select count(*) from pending_reviews where hint_shown")
        .query(Integer.class)
        .single();
  }

  private int statusOfHintWith(String session) {
    return mvc.post()
        .uri("/reviews/word-38/hint")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session)
        .exchange()
        .getResponse()
        .getStatus();
  }
}
