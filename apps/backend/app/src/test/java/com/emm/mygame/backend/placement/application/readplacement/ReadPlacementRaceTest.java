package com.emm.mygame.backend.placement.application.readplacement;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.PlacementView;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
class ReadPlacementRaceTest extends SharedPostgres {

  private static final ReadPlacementCommand ANA_READS = new ReadPlacementCommand(AccountRows.ANA);
  private static final Duration READ_ENDS_WITHIN = Duration.ofSeconds(10);

  private final ReadPlacement readPlacement;
  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  ReadPlacementRaceTest(
      ReadPlacement readPlacement,
      PlayerRepository players,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.readPlacement = readPlacement;
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void register_ana() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void a_read_waits_while_another_transaction_holds_the_players_lock() {
    Race<PlacementView> race = raceAReadAgainst(() -> players.lock(AccountRows.ANA));

    assertThat(race.second()).succeedsWithin(READ_ENDS_WITHIN).isEqualTo(new OfferedPlacement());
    assertThatTheSecondWaitedForThePlayer(race);
  }

  @Test
  void a_read_that_waited_answers_with_the_band_started_meanwhile() {
    Race<PlacementView> race = raceAReadAgainst(this::startBandOne);

    assertThat(race.second()).succeedsWithin(READ_ENDS_WITHIN).isEqualTo(new ClosedPlacement());
  }

  private Race<PlacementView> raceAReadAgainst(Runnable firstMutation) {
    return race(
        transactions,
        firstMutation,
        () -> CompletableFuture.supplyAsync(() -> readPlacement.execute(ANA_READS)));
  }

  private void startBandOne() {
    players.lock(AccountRows.ANA);
    jdbc.sql("insert into band_starts (player_id, band, started_at) values (?, 1, now())")
        .param(AccountRows.ANA.value())
        .update();
  }
}
