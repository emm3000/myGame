package com.emm.mygame.backend.account.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.Mailpit;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.application.requestpasswordreset.RequestPasswordReset;
import com.emm.mygame.backend.account.application.requestpasswordreset.RequestPasswordResetCommand;
import com.emm.mygame.backend.account.application.sendresetmail.SendResetMail;
import com.emm.mygame.backend.account.application.sendresetmail.SendResetMailCommand;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.ResetLink;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class ResetMailTest extends SharedPostgres {

  private static final Instant VERIFIED_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant NOW = Instant.parse("2026-12-20T09:00:00Z");

  @TestBean private Clock clock;

  private final RequestPasswordReset requestPasswordReset;
  private final SendResetMail sendResetMail;
  private final MockMvcTester mvc;
  private final JdbcClient jdbc;

  ResetMailTest(
      RequestPasswordReset requestPasswordReset,
      SendResetMail sendResetMail,
      MockMvcTester mvc,
      JdbcClient jdbc) {
    this.requestPasswordReset = requestPasswordReset;
    this.sendResetMail = sendResetMail;
    this.mvc = mvc;
    this.jdbc = jdbc;
  }

  @DynamicPropertySource
  static void nameTheMailServer(DynamicPropertyRegistry registry) {
    registry.add("SMTP_URL", Mailpit::smtpUrl);
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void clear_the_accounts() {
    Mailpit.empty();
    AccountRows.clear(jdbc);
  }

  @ParameterizedTest
  @CsvSource({"ES, Cambia tu contraseña", "NONE, Change your password"})
  void a_reset_link_is_mailed_in_the_players_language(Scaffold scaffold, String subject) {
    Mailpit.Message received = mailAResetLinkToAnaOn(scaffold);

    assertThat(received.to())
        .extracting(Mailpit.Address::address)
        .isEqualTo(List.of("ana@example.com"));
    assertThat(received.subject()).isEqualTo(subject);
  }

  @ParameterizedTest
  @EnumSource(Scaffold.class)
  void the_token_in_the_mails_link_resets_the_password(Scaffold scaffold) {
    String token = mailAResetLinkToAnaOn(scaffold).resetToken();

    assertThat(resetPasswordWith(token)).isEqualTo(204);
  }

  private Mailpit.Message mailAResetLinkToAnaOn(Scaffold scaffold) {
    AccountRows.register(
        jdbc, new Player(AccountRows.ANA, "ana@example.com", scaffold, 0, VERIFIED_AT));
    ResetLink link =
        requestPasswordReset
            .execute(new RequestPasswordResetCommand("ana@example.com"))
            .orElseThrow();
    assertThat(sendResetMail.execute(new SendResetMailCommand(link))).isEqualTo(MailDelivery.SENT);
    return Mailpit.messages().getFirst();
  }

  private int resetPasswordWith(String token) {
    return mvc.post()
        .uri("/auth/reset-password")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"" + token + "\",\"password\":\"acero-y-trigo\"}")
        .exchange()
        .getResponse()
        .getStatus();
  }
}
