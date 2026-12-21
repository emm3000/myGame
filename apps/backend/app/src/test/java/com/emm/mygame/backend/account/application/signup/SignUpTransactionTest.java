package com.emm.mygame.backend.account.application.signup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.PoolWatchingHasher;
import com.emm.mygame.backend.account.domain.EmailAddress;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(PoolWatchingHasher.WatchedPool.class)
class SignUpTransactionTest extends SharedPostgres {

  private final SignUp signUp;
  private final PoolWatchingHasher passwords;
  private final JdbcClient jdbc;

  SignUpTransactionTest(SignUp signUp, PoolWatchingHasher passwords, JdbcClient jdbc) {
    this.signUp = signUp;
    this.passwords = passwords;
    this.jdbc = jdbc;
  }

  @BeforeEach
  void clear_the_accounts() {
    AccountRows.clear(jdbc);
    passwords.forgetEarlierCalls();
  }

  @AfterEach
  void let_tokens_be_issued() {
    jdbc.sql("alter table account_tokens drop constraint if exists no_token").update();
  }

  @Test
  void a_failure_to_issue_the_token_leaves_no_player() {
    failToIssueTheToken();

    assertThat(rowsOf("players")).isZero();
  }

  @Test
  void a_failure_to_issue_the_token_leaves_no_session() {
    failToIssueTheToken();

    assertThat(rowsOf("sessions")).isZero();
  }

  @Test
  void no_connection_is_in_use_while_the_password_is_hashed() {
    signUpAna();

    assertThat(passwords.connectionsInUseAtEachCall()).containsExactly(0);
  }

  private void signUpAna() {
    signUp.execute(
        new SignUpCommand(
            EmailAddress.of("ana@example.com"), NewPassword.of("piedra-y-oro"), Scaffold.ES));
  }

  private void failToIssueTheToken() {
    jdbc.sql("alter table account_tokens add constraint no_token check (false)").update();

    assertThatThrownBy(this::signUpAna).isInstanceOf(DataIntegrityViolationException.class);
  }

  private int rowsOf(String table) {
    return jdbc.sql("select count(*) from " + table).query(Integer.class).single();
  }
}
