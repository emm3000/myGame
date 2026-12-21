package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionOperations;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

public abstract class SharedPostgres {

  private static final DockerImageName CI_IMAGE =
      DockerImageName.parse(
              "mirror.gcr.io/library/postgres:18.6@sha256:e3d24f6906d0760bf4da0dae872415391ededefad23fd471c47dc53b0ddf3c42")
          .asCompatibleSubstituteFor("postgres");

  protected static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(CI_IMAGE);

  private static final int PROBE_LIMIT = 1000;

  static {
    POSTGRES.start();
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .load()
        .migrate();
  }

  @DynamicPropertySource
  static void nameTheDataSource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  protected record Race<T>(CompletableFuture<T> second, Optional<String> waitingStatement) {}

  protected static <T> Race<T> race(
      TransactionOperations transactions,
      Runnable first,
      Supplier<CompletableFuture<T>> startSecond) {
    return transactions.execute(_ -> {
      first.run();
      CompletableFuture<T> second = startSecond.get();
      return new Race<>(second, statementWaitingOnALockBefore(second));
    });
  }

  protected static void assertThatTheSecondWaitedForThePlayer(Race<?> race) {
    assertThat(race.waitingStatement())
        .get()
        .asString()
        .contains(" from players ", " for no key update");
  }

  protected static Optional<String> statementWaitingOnALockBefore(CompletableFuture<?> second) {
    JdbcClient observer =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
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
    throw new AssertionError("The second call neither waited on a lock nor finished");
  }
}
