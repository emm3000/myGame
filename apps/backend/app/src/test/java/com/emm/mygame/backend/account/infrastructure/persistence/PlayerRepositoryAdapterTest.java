package com.emm.mygame.backend.account.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerRepositoryContractTest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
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

  @Test
  void verifying_an_email_changes_no_other_column() {
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    Map<String, Object> before = storedPlayer();
    Instant verifiedAt = Instant.parse("2026-12-20T09:00:00Z");

    Player ana = players.find(AccountRows.ANA).orElseThrow();
    ana.verifyEmail(verifiedAt);
    players.save(ana);

    Map<String, Object> expected = new HashMap<>(before);
    expected.put("email_verified_at", Timestamp.from(verifiedAt));
    assertThat(storedPlayer()).isEqualTo(expected);
  }

  private Map<String, Object> storedPlayer() {
    return jdbc.sql("select * from players").query().singleRow();
  }

  @Nested
  class OnPostgres extends PlayerRepositoryContractTest {

    @Override
    protected PlayerRepository players() {
      return players;
    }

    @Override
    protected void register(Player player) {
      AccountRows.register(jdbc, player);
    }
  }
}
