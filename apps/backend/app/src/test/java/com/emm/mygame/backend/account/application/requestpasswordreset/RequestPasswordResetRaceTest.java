package com.emm.mygame.backend.account.application.requestpasswordreset;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.application.verifyemail.VerifyEmail;
import com.emm.mygame.backend.account.application.verifyemail.VerifyEmailCommand;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.ResetLink;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class RequestPasswordResetRaceTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Duration REQUEST_ENDS_WITHIN = Duration.ofSeconds(10);

  @TestBean private Clock clock;

  private final RequestPasswordReset requestPasswordReset;
  private final VerifyEmail verifyEmail;
  private final AccountTokenRepository accountTokens;
  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  RequestPasswordResetRaceTest(
      RequestPasswordReset requestPasswordReset,
      VerifyEmail verifyEmail,
      AccountTokenRepository accountTokens,
      PlayerRepository players,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.requestPasswordReset = requestPasswordReset;
    this.verifyEmail = verifyEmail;
    this.accountTokens = accountTokens;
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void send_ana_a_verify_link() {
    AccountRows.clear(jdbc);
    AccountRows.register(
        jdbc, new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null));
    accountTokens.save(
        AccountToken.issuedAt(
            NOW, TokenDigest.of("verify-link-token"), AccountRows.ANA, AccountTokenKind.VERIFY));
  }

  @Test
  void a_request_that_waits_for_the_verification_answers_a_link_in_the_scaffold_stored_by_then() {
    Race<Optional<ResetLink>> race =
        race(
            transactions,
            jdbc,
            this::verifyAnaWithoutAScaffold,
            () -> CompletableFuture.supplyAsync(this::requestForAna));

    assertThat(race.second()).succeedsWithin(REQUEST_ENDS_WITHIN);
    assertThat(race.second().join()).map(ResetLink::scaffold).contains(Scaffold.NONE);
    assertThatTheSecondWaitedForThePlayer(race);
  }

  private void verifyAnaWithoutAScaffold() {
    verifyEmail.execute(new VerifyEmailCommand("verify-link-token"));
    players.storeScaffold(AccountRows.ANA, Scaffold.NONE);
  }

  private Optional<ResetLink> requestForAna() {
    return requestPasswordReset.execute(new RequestPasswordResetCommand("ana@example.com"));
  }
}
