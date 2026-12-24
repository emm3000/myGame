package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class SharedPostgresTest extends SharedPostgres {

  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);
  private static final int RACED_LOCK = 1;
  private static final int UNRELATED_LOCK = 2;

  private record Session(TransactionTemplate transactions, JdbcClient jdbc) {

    static Session open() {
      var database =
          new DriverManagerDataSource(
              POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
      return new Session(
          new TransactionTemplate(new JdbcTransactionManager(database)),
          JdbcClient.create(database));
    }

    void take(int lock) {
      jdbc.sql("select pg_advisory_xact_lock(?)").param(lock).query().singleRow();
    }
  }

  @Test
  void a_statement_another_transaction_blocks_is_not_taken_for_the_second_calls() {
    Session racing = Session.open();
    Session unrelated = Session.open();

    CompletableFuture<Void> unrelatedSecond =
        unrelated
            .transactions()
            .execute(_ -> {
              unrelated.take(UNRELATED_LOCK);
              CompletableFuture<Void> waiting =
                  CompletableFuture.runAsync(() -> unrelated.take(UNRELATED_LOCK));
              assertThat(statementWaitingOnALockBefore(unrelated.jdbc(), waiting)).isPresent();

              Race<Void> race =
                  race(
                      racing.transactions(),
                      racing.jdbc(),
                      () -> racing.take(RACED_LOCK),
                      () -> CompletableFuture.completedFuture(null));

              assertThat(race.waitingStatement()).isEmpty();
              return waiting;
            });

    assertThat(unrelatedSecond).succeedsWithin(SECOND_ENDS_WITHIN);
  }
}
