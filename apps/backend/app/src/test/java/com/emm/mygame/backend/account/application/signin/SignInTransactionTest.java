package com.emm.mygame.backend.account.application.signin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class SignInTransactionTest extends SharedPostgres {

  private static final String ANAS_PASSWORD = "piedra-y-oro";

  private final SignIn signIn;
  private final PoolWatchingHasher passwords;

  SignInTransactionTest(SignIn signIn, PoolWatchingHasher passwords) {
    this.signIn = signIn;
    this.passwords = passwords;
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
    private final List<Integer> connectionsInUse = new ArrayList<>();

    PoolWatchingHasher(HikariDataSource pool) {
      this.pool = pool;
    }

    @Override
    public boolean matches(PasswordHash stored, String password) {
      countConnections();
      return super.matches(stored, password);
    }

    @Override
    public boolean matchesDecoy(String password) {
      countConnections();
      return super.matchesDecoy(password);
    }

    private void countConnections() {
      connectionsInUse.add(pool.getHikariPoolMXBean().getActiveConnections());
    }
  }

  @BeforeEach
  void register_ana(@Autowired PlayerRepository players, @Autowired JdbcClient jdbc) {
    AccountRows.clear(jdbc);
    var ana = new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null);
    players.add(ana, passwords.hashOf(ANAS_PASSWORD), Instant.parse("2026-12-20T08:00:00Z"));
    passwords.connectionsInUse.clear();
  }

  @Test
  void no_connection_is_in_use_while_a_known_email_is_checked() {
    signIn.execute(new SignInCommand("ana@example.com", ANAS_PASSWORD));

    assertThat(passwords.connectionsInUse).containsExactly(0);
  }

  @Test
  void no_connection_is_in_use_while_an_unknown_email_is_checked() {
    assertThatThrownBy(() -> signIn.execute(new SignInCommand("nobody@example.com", ANAS_PASSWORD)))
        .isInstanceOf(InvalidCredentialsException.class);

    assertThat(passwords.connectionsInUse).containsExactly(0);
  }
}
