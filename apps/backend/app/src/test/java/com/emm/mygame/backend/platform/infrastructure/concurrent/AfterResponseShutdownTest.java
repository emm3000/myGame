package com.emm.mygame.backend.platform.infrastructure.concurrent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.emm.mygame.backend.BackendApplication;
import com.emm.mygame.backend.SharedPostgres;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

class AfterResponseShutdownTest extends SharedPostgres {

  private static final Duration CLOSES_WITHIN = Duration.ofSeconds(5);

  @Test
  void work_held_while_the_context_closes_still_reads_the_database() throws InterruptedException {
    ConfigurableApplicationContext context = startTheBackend();
    JdbcClient jdbc = context.getBean(JdbcClient.class);
    var held = new HeldWork();
    CompletableFuture<Integer> read = new CompletableFuture<>();
    context
        .getBean(AfterResponse.class)
        .defer(
            "reset request",
            () -> {
              held.run();
              read.completeAsync(
                  () -> jdbc.sql("select 1").query(Integer.class).single(), Runnable::run);
            });
    held.started();

    Thread closer = Thread.ofPlatform().start(context::close);
    await().atMost(CLOSES_WITHIN).until(() -> !closer.isAlive() || waitsForTheWork(closer));
    held.release();

    assertThat(read).succeedsWithin(CLOSES_WITHIN).isEqualTo(1);
    assertThat(closer.join(CLOSES_WITHIN)).isTrue();
  }

  private static ConfigurableApplicationContext startTheBackend() {
    return SpringApplication.run(
        BackendApplication.class,
        "--server.port=0",
        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
        "--spring.datasource.username=" + POSTGRES.getUsername(),
        "--spring.datasource.password=" + POSTGRES.getPassword());
  }

  private static boolean waitsForTheWork(Thread closer) {
    return Stream.of(closer.getStackTrace())
        .anyMatch(frame -> frame.getClassName().equals(AfterResponse.class.getName()));
  }
}
