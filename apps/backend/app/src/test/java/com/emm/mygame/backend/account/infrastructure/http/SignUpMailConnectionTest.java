package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.PoolWatchingMailer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PoolWatchingMailer.UnreachableMailServer.class)
class SignUpMailConnectionTest extends SharedPostgres {

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final PoolWatchingMailer mailer;

  SignUpMailConnectionTest(MockMvcTester mvc, JdbcClient jdbc, PoolWatchingMailer mailer) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.mailer = mailer;
  }

  @BeforeEach
  void clear_the_accounts() {
    AccountRows.clear(jdbc);
    mailer.forgetEarlierSends();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/auth/sign-up", "/auth/sign-up/native"})
  void no_connection_is_in_use_while_a_sign_ups_mail_is_sent(String route) {
    assertThat(
            mvc.post()
                .uri(route)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"email":"ana@example.com","password":"piedra-y-oro","scaffold":"es"}
                    """))
        .hasStatus(201);

    assertThat(mailer.connectionsInUseAtEachSend()).containsExactly(0);
  }
}
