package com.emm.mygame.backend.account.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerRepositoryContractTest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class PlayerRepositoryAdapterTest extends SharedPostgres {

  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  PlayerRepositoryAdapterTest(
      PlayerRepository players, JdbcClient jdbc, TransactionOperations transactions) {
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void clear_the_players() {
    AccountRows.clear(jdbc);
  }

  @Test
  void writes_only_the_columns_that_changed() {
    AccountRows.register(jdbc, AccountRows.ANA, "es");

    transactions.executeWithoutResult(_ -> {
      Player ana = players.find(AccountRows.ANA).orElseThrow();
      jdbc.sql("update players set scaffold = 'none'").update();
      ana.verifyEmail(Instant.parse("2026-12-20T08:00:00Z"));
      players.save(ana);
    });

    assertThat(jdbc.sql("select scaffold::text from players").query(String.class).single())
        .isEqualTo("none");
  }

  @Nested
  class OnPostgres extends PlayerRepositoryContractTest {

    @Override
    protected PlayerRepository players() {
      return players;
    }

    @Override
    protected void register(PlayerId id, Scaffold scaffold) {
      AccountRows.register(jdbc, id, scaffold.name().toLowerCase(Locale.ROOT));
    }
  }
}
