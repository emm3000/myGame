package com.emm.mygame.backend.account.infrastructure.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.application.signup.SignUp;
import com.emm.mygame.backend.account.application.signup.SignUpCommand;
import com.emm.mygame.backend.account.domain.EmailAddress;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class PlayerSignedUpListenerTest extends SharedPostgres {

  private static final List<Integer> CONNECTIONS_IN_USE_AT_EACH_SEND = new CopyOnWriteArrayList<>();

  @TestBean private TokenGenerator tokens;

  private final SignUp signUp;
  private final JdbcClient jdbc;

  PlayerSignedUpListenerTest(SignUp signUp, JdbcClient jdbc) {
    this.signUp = signUp;
    this.jdbc = jdbc;
  }

  @TestConfiguration
  static class BrokenMailer {

    @Bean
    @Primary
    Mailer brokenMailer(DataSource dataSource) throws SQLException {
      HikariDataSource pool = dataSource.unwrap(HikariDataSource.class);
      return _ -> {
        CONNECTIONS_IN_USE_AT_EACH_SEND.add(pool.getHikariPoolMXBean().getActiveConnections());
        throw new IllegalStateException("the mailer broke");
      };
    }
  }

  static TokenGenerator tokens() {
    return () -> new Token("link-token");
  }

  @BeforeEach
  void clear_the_accounts() {
    CONNECTIONS_IN_USE_AT_EACH_SEND.clear();
    AccountRows.clear(jdbc);
  }

  @Test
  void the_sign_ups_connection_is_still_in_use_while_the_mail_is_sent() {
    signUpAna();

    assertThat(CONNECTIONS_IN_USE_AT_EACH_SEND).containsExactly(1);
  }

  @Test
  void a_listener_that_breaks_leaves_the_player_signed_up() {
    signUpAna();

    assertThat(jdbc.sql("select count(*) from players").query(Integer.class).single()).isOne();
  }

  @Test
  void a_listener_that_breaks_is_logged_without_the_link_or_its_reader(CapturedOutput output) {
    signUpAna();

    assertThat(output).contains("the mailer broke").doesNotContain("link-token", "ana@example.com");
  }

  private void signUpAna() {
    signUp.execute(
        new SignUpCommand(
            EmailAddress.of("ana@example.com"), NewPassword.of("piedra-y-oro"), Scaffold.ES));
  }
}
