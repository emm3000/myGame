package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.PoolWatchingMailer;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.platform.infrastructure.concurrent.AfterResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@Import(PoolWatchingMailer.UnreachableMailServer.class)
class RequestPasswordResetControllerTest extends SharedPostgres {

  private static final Duration ANSWERS_WITHIN = Duration.ofSeconds(5);
  private static final Duration SETTLES_WITHIN = Duration.ofSeconds(10);

  @TestBean private TokenGenerator tokens;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;
  private final AfterResponse afterResponse;
  private final PoolWatchingMailer mailer;

  RequestPasswordResetControllerTest(
      MockMvcTester mvc,
      JdbcClient jdbc,
      TransactionOperations transactions,
      AfterResponse afterResponse,
      PoolWatchingMailer mailer) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.transactions = transactions;
    this.afterResponse = afterResponse;
    this.mailer = mailer;
  }

  static TokenGenerator tokens() {
    return () -> new Token("new-link-token");
  }

  @BeforeEach
  void register_ana_with_a_verified_email() {
    mailer.forgetEarlierSends();
    AccountRows.clear(jdbc);
    AccountRows.register(
        jdbc,
        new Player(
            AccountRows.ANA,
            "ana@example.com",
            Scaffold.ES,
            0,
            Instant.parse("2026-12-20T08:00:00Z")));
  }

  @Test
  void the_answer_leaves_while_the_accounts_lookup_waits() {
    Optional<String> waitingLookup =
        transactions.execute(_ -> {
          jdbc.sql("lock table players in access exclusive mode").update();
          assertThat(CompletableFuture.supplyAsync(this::askForALink))
              .succeedsWithin(ANSWERS_WITHIN)
              .isEqualTo(202);
          return statementWaitingOnALockBefore(jdbc, new CompletableFuture<>());
        });

    assertThat(waitingLookup).get().asString().contains(" from players ");
    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
  }

  @Test
  void no_connection_of_the_pool_is_in_use_while_the_mail_is_sent() {
    askForALink();

    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
    assertThat(mailer.connectionsInUseAtEachSend()).containsExactly(0);
  }

  @Test
  void a_mail_that_is_not_sent_is_logged_without_its_link_or_its_reader(CapturedOutput output) {
    askForALink();

    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
    assertThat(output)
        .contains("reset request MailNotSent")
        .doesNotContain("new-link-token", "@example.com");
  }

  private int askForALink() {
    return mvc.post()
        .uri("/auth/forgot-password")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"ana@example.com\"}")
        .exchange()
        .getResponse()
        .getStatus();
  }
}
