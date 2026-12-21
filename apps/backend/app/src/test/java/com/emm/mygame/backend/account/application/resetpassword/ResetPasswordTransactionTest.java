package com.emm.mygame.backend.account.application.resetpassword;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class ResetPasswordTransactionTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final TokenDigest RESET_LINK = TokenDigest.of("reset-link-token");
  private static final TokenDigest PHONE = TokenDigest.of("phone-session");
  private static final String OLD_PASSWORD = "piedra-y-oro";
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);
  private static final int PROBE_LIMIT = 1000;

  @TestBean private Clock clock;

  private final ResetPassword resetPassword;
  private final PoolWatchingHasher passwords;
  private final AccountTokenRepository accountTokens;
  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;
  private final JdbcClient observer =
      JdbcClient.create(
          new DriverManagerDataSource(
              POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));

  ResetPasswordTransactionTest(
      ResetPassword resetPassword,
      PoolWatchingHasher passwords,
      AccountTokenRepository accountTokens,
      PlayerRepository players,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.resetPassword = resetPassword;
    this.passwords = passwords;
    this.accountTokens = accountTokens;
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @TestConfiguration
  static class WatchedPool {

    @Bean
    @Primary
    PoolWatchingHasher poolWatchingHasher(DataSource dataSource) throws SQLException {
      return new PoolWatchingHasher(dataSource.unwrap(HikariDataSource.class));
    }
  }

  static class PoolWatchingHasher extends InMemoryPasswordHasher {

    private final HikariDataSource pool;
    private int connectionsInUse;

    PoolWatchingHasher(HikariDataSource pool) {
      this.pool = pool;
    }

    @Override
    public PasswordHash hashOf(String password) {
      connectionsInUse = pool.getHikariPoolMXBean().getActiveConnections();
      return super.hashOf(password);
    }
  }

  @BeforeEach
  void send_ana_a_reset_link() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    players.storePasswordHash(AccountRows.ANA, passwords.hashOf(OLD_PASSWORD));
    accountTokens.save(
        AccountToken.issuedAt(NOW, RESET_LINK, AccountRows.ANA, AccountTokenKind.RESET));
    AccountRows.openSession(jdbc, PHONE, NOW.plusSeconds(1));
  }

  @AfterEach
  void let_sessions_close() {
    jdbc.sql("drop table if exists pinned_sessions").update();
  }

  @Test
  void a_failure_to_close_the_sessions_leaves_the_token_unused() {
    failToCloseTheSessions();

    assertThat(accountTokens.find(RESET_LINK).orElseThrow().usedAt()).isEmpty();
  }

  @Test
  void a_failure_to_close_the_sessions_keeps_the_old_password() {
    failToCloseTheSessions();

    assertThat(passwords.matches(AccountRows.passwordHashOf(jdbc, AccountRows.ANA), OLD_PASSWORD))
        .isTrue();
  }

  @Test
  void no_connection_is_in_use_while_the_password_is_hashed() {
    resetTo("acero-y-trigo");

    assertThat(passwords.connectionsInUse).isZero();
  }

  @Test
  void a_second_reset_waits_on_the_players_row_lock() {
    Race race = raceTwoResets();

    assertThat(race.waitingStatement())
        .get()
        .asString()
        .contains(" from players ", " for no key update");
  }

  @Test
  void a_second_reset_is_refused_once_the_first_commits() {
    Race race = raceTwoResets();

    assertThat(race.second())
        .failsWithin(SECOND_ENDS_WITHIN)
        .withThrowableThat()
        .withCauseInstanceOf(TokenInvalidException.class);
  }

  private void resetTo(String password) {
    resetPassword.execute(new ResetPasswordCommand("reset-link-token", NewPassword.of(password)));
  }

  private void failToCloseTheSessions() {
    jdbc.sql("create table pinned_sessions (token_digest text references sessions)").update();
    jdbc.sql("insert into pinned_sessions select token_digest from sessions").update();

    assertThatThrownBy(() -> resetTo("acero-y-trigo"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private Race raceTwoResets() {
    return transactions.execute(_ -> {
      resetTo("the-first-password");
      CompletableFuture<Void> second =
          CompletableFuture.runAsync(() -> resetTo("the-second-password"));
      return new Race(second, statementWaitingOnALockBefore(second));
    });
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
    throw new AssertionError("The second reset neither waited on a lock nor finished");
  }

  private record Race(CompletableFuture<Void> second, Optional<String> waitingStatement) {}
}
