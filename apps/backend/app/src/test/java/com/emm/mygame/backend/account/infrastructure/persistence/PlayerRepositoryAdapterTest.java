package com.emm.mygame.backend.account.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.EmailTakenException;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerRepositoryContractTest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class PlayerRepositoryAdapterTest extends SharedPostgres {

  private static final PasswordHash PASSWORD = new PasswordHash("a-password-hash");
  private static final Instant SIGNED_UP_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final Player ANA =
      new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null);
  private static final Player SECOND_ANA =
      new Player(new PlayerId(new UUID(0, 2)), "Ana@Example.com", Scaffold.ES, 0, null);
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  PlayerRepositoryAdapterTest(
      PlayerRepository players, JdbcClient jdbc, TransactionOperations transactions) {
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @TestConfiguration
  static class RecordedStatements {

    @Bean
    HibernatePropertiesCustomizer recordStatements() {
      StatementInspector inspector =
          sql -> {
            STATEMENTS.add(sql);
            return sql;
          };
      return properties -> properties.put(JdbcSettings.STATEMENT_INSPECTOR, inspector);
    }
  }

  @BeforeEach
  void clear_the_players() {
    AccountRows.clear(jdbc);
  }

  @Test
  void writes_only_the_columns_that_changed() {
    AccountRows.register(jdbc, AccountRows.ANA);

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
    AccountRows.register(jdbc, AccountRows.ANA);
    Map<String, Object> before = storedPlayer();
    Instant verifiedAt = Instant.parse("2026-12-20T09:00:00Z");

    Player ana = players.find(AccountRows.ANA).orElseThrow();
    ana.verifyEmail(verifiedAt);
    players.save(ana);

    Map<String, Object> expected = new HashMap<>(before);
    expected.put("email_verified_at", Timestamp.from(verifiedAt));
    assertThat(storedPlayer()).isEqualTo(expected);
  }

  @Test
  void stores_a_new_players_password_hash_and_the_callers_instant() {
    players.add(ANA, PASSWORD, SIGNED_UP_AT);

    assertThat(storedPlayer())
        .containsEntry("password_hash", "a-password-hash")
        .containsEntry("created_at", Timestamp.from(SIGNED_UP_AT));
  }

  @Test
  void adds_a_player_with_one_insert_and_no_select() {
    STATEMENTS.clear();

    players.add(ANA, PASSWORD, SIGNED_UP_AT);

    assertThat(STATEMENTS).singleElement().asString().startsWithIgnoringCase("insert into players");
  }

  @Test
  void refuses_a_taken_email_before_the_transaction_ends() {
    players.add(ANA, PASSWORD, SIGNED_UP_AT);

    transactions.executeWithoutResult(transaction -> {
      transaction.setRollbackOnly();
      assertThatThrownBy(() -> players.add(SECOND_ANA, PASSWORD, SIGNED_UP_AT))
          .isInstanceOf(EmailTakenException.class);
    });
  }

  @Test
  void writes_a_taken_email_to_no_log_line(CapturedOutput output) {
    players.add(ANA, PASSWORD, SIGNED_UP_AT);

    assertThatThrownBy(() -> players.add(SECOND_ANA, PASSWORD, SIGNED_UP_AT))
        .isInstanceOf(EmailTakenException.class);

    assertThat(output.getAll().toLowerCase(Locale.ROOT).contains("ana@example.com")).isFalse();
  }

  @Test
  void of_two_players_added_at_once_with_one_email_the_second_waits_and_is_refused() {
    CompletableFuture<Void> second =
        transactions.execute(_ -> {
          players.add(ANA, PASSWORD, SIGNED_UP_AT);
          CompletableFuture<Void> waiting =
              CompletableFuture.runAsync(() -> players.add(SECOND_ANA, PASSWORD, SIGNED_UP_AT));
          assertThat(statementWaitingOnALockBefore(waiting)).isPresent();
          return waiting;
        });

    assertThat(second)
        .failsWithin(SECOND_ENDS_WITHIN)
        .withThrowableThat()
        .withCauseInstanceOf(EmailTakenException.class);
    assertThat(storedPlayer()).containsEntry("id", AccountRows.ANA.value());
  }

  @Test
  void of_two_scaffold_changes_at_once_the_second_waits_and_answers_the_next_version() {
    players.add(ANA, PASSWORD, SIGNED_UP_AT);

    CompletableFuture<Integer> second =
        transactions.execute(_ -> {
          assertThat(versionAfterChangingTo(Scaffold.NONE)).isEqualTo(1);
          CompletableFuture<Integer> waiting =
              CompletableFuture.supplyAsync(() -> versionAfterChangingTo(Scaffold.ES));
          assertThat(statementWaitingOnALockBefore(waiting)).isPresent();
          return waiting;
        });

    assertThat(second).succeedsWithin(SECOND_ENDS_WITHIN).isEqualTo(2);
    assertThat(storedPlayer()).containsEntry("scaffold_version", 2);
  }

  private int versionAfterChangingTo(Scaffold scaffold) {
    return players.storeScaffold(AccountRows.ANA, scaffold).orElseThrow().scaffoldVersion();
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

    @Override
    protected PasswordHash findPasswordHash(PlayerId id) {
      return AccountRows.findPasswordHash(jdbc, id);
    }
  }
}
