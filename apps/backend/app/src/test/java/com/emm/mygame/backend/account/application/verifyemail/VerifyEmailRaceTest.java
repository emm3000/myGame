package com.emm.mygame.backend.account.application.verifyemail;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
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
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class VerifyEmailRaceTest extends SharedPostgres {

  private static final VerifyEmailCommand VERIFY_LINK = new VerifyEmailCommand("verify-link-token");
  private static final TokenDigest VERIFY_DIGEST = TokenDigest.of(VERIFY_LINK.token());
  private static final Instant FIRST_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant SECOND_AT = FIRST_AT.plus(Duration.ofMinutes(1));
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);
  private static final int PROBE_LIMIT = 1000;

  @TestBean private Clock clock;

  private final VerifyEmail secondVerifyEmail;
  private final AccountTokenRepository accountTokens;
  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;
  private final JdbcClient observer =
      JdbcClient.create(
          new DriverManagerDataSource(
              POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));

  VerifyEmailRaceTest(
      VerifyEmail secondVerifyEmail,
      AccountTokenRepository accountTokens,
      PlayerRepository players,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.secondVerifyEmail = secondVerifyEmail;
    this.accountTokens = accountTokens;
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  static Clock clock() {
    return Clock.fixed(SECOND_AT, ZoneOffset.UTC);
  }

  @BeforeEach
  void send_ana_a_link() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    accountTokens.save(
        new AccountToken(
            VERIFY_DIGEST,
            AccountRows.ANA,
            AccountTokenKind.VERIFY,
            FIRST_AT.plus(Duration.ofHours(1)),
            null));
  }

  @Test
  void a_second_redemption_waits_on_the_players_row_lock() {
    Race race = raceASecondRedemptionAgainst(this::redeemFirst);

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN);
    assertThat(race.waitingStatement())
        .get()
        .asString()
        .contains(" from players ", " for no key update");
  }

  @Test
  void a_second_redemption_keeps_the_instant_the_token_was_first_used() {
    Race race = raceASecondRedemptionAgainst(this::redeemFirst);

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN);
    assertThat(accountTokens.find(VERIFY_DIGEST).orElseThrow().usedAt()).contains(FIRST_AT);
  }

  @Test
  void a_second_redemption_keeps_the_instant_the_email_was_first_verified() {
    Race race = raceASecondRedemptionAgainst(this::redeemFirst);

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN);
    assertThat(players.find(AccountRows.ANA).orElseThrow().emailVerifiedAt()).contains(FIRST_AT);
  }

  @Test
  void a_token_deleted_while_a_redemption_waits_is_refused() {
    Race race =
        raceASecondRedemptionAgainst(() -> {
          players.lock(AccountRows.ANA);
          jdbc.sql("delete from account_tokens").update();
        });

    assertThat(race.second())
        .failsWithin(SECOND_ENDS_WITHIN)
        .withThrowableThat()
        .withCauseInstanceOf(TokenInvalidException.class);
  }

  private Race raceASecondRedemptionAgainst(Runnable firstMutation) {
    return transactions.execute(_ -> {
      firstMutation.run();
      CompletableFuture<Void> second =
          CompletableFuture.runAsync(() -> secondVerifyEmail.execute(VERIFY_LINK));
      return new Race(second, statementWaitingOnALockBefore(second));
    });
  }

  private void redeemFirst() {
    var firstVerifyEmail =
        new VerifyEmail(accountTokens, players, Clock.fixed(FIRST_AT, ZoneOffset.UTC));
    firstVerifyEmail.execute(VERIFY_LINK);
  }

  private Optional<String> statementWaitingOnALockBefore(CompletableFuture<Void> second) {
    for (int probes = 0; probes < PROBE_LIMIT; probes++) {
      Optional<String> waiting =
          observer
              .sql(
                  """
                  select query from pg_stat_activity
                  where datname = current_database() and wait_event_type = 'Lock'
                  """)
              .query(String.class)
              .optional();
      if (waiting.isPresent() || second.isDone()) {
        return waiting;
      }
    }
    throw new AssertionError("The second redemption neither waited on a lock nor finished");
  }

  private record Race(CompletableFuture<Void> second, Optional<String> waitingStatement) {}
}
