package com.emm.mygame.backend.account.application.checkpassword;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.PoolWatchingHasher;
import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(PoolWatchingHasher.WatchedPool.class)
class CheckPasswordTransactionTest extends SharedPostgres {

  private static final String ANAS_PASSWORD = "piedra-y-oro";

  private final CheckPassword checkPassword;
  private final PoolWatchingHasher passwords;

  CheckPasswordTransactionTest(CheckPassword checkPassword, PoolWatchingHasher passwords) {
    this.checkPassword = checkPassword;
    this.passwords = passwords;
  }

  @BeforeEach
  void register_ana(@Autowired PlayerRepository players, @Autowired JdbcClient jdbc) {
    AccountRows.clear(jdbc);
    var ana = new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null);
    players.add(ana, passwords.hashOf(ANAS_PASSWORD), Instant.parse("2026-12-20T08:00:00Z"));
    passwords.forgetEarlierCalls();
  }

  @Test
  void no_connection_is_in_use_while_a_known_email_is_checked() {
    checkPassword.execute(new CheckPasswordCommand("ana@example.com", ANAS_PASSWORD));

    assertThat(passwords.connectionsInUseAtEachCall()).containsExactly(0);
  }

  @Test
  void no_connection_is_in_use_while_an_unknown_email_is_checked() {
    assertThatThrownBy(() ->
            checkPassword.execute(new CheckPasswordCommand("nobody@example.com", ANAS_PASSWORD)))
        .isInstanceOf(InvalidCredentialsException.class);

    assertThat(passwords.connectionsInUseAtEachCall()).containsExactly(0);
  }
}
