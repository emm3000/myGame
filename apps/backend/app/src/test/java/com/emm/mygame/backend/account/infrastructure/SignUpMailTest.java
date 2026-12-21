package com.emm.mygame.backend.account.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.Mailpit;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
class SignUpMailTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;

  SignUpMailTest(MockMvcTester mvc, JdbcClient jdbc) {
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

  @AfterEach
  void let_tokens_be_issued() {
    jdbc.sql("alter table account_tokens drop constraint if exists no_token").update();
  }

  @ParameterizedTest
  @CsvSource({"es, Confirma tu correo", "none, Confirm your email"})
  void a_sign_up_mails_the_player_in_their_language(String scaffold, String subject) {
    assertThat(signUpAnaIn(scaffold)).isEqualTo(201);

    assertThat(mailedToAna()).containsExactly(subject);
  }

  @ParameterizedTest
  @CsvSource({"es", "none"})
  void the_token_in_the_mails_link_verifies_the_email(String scaffold) {
    signUpAnaIn(scaffold);

    String token = Mailpit.messages().getFirst().verifyToken();
    assertThat(post("/auth/verify-email", "{\"token\":\"" + token + "\"}")).isEqualTo(204);
  }

  @Test
  void a_taken_email_is_sent_nothing() {
    signUpAnaIn("es");
    Mailpit.empty();

    assertThat(signUpAnaIn("es")).isEqualTo(409);
    assertThat(mailedToAna()).isEmpty();
  }

  @Test
  void a_sign_up_that_rolls_back_sends_nothing() {
    jdbc.sql("alter table account_tokens add constraint no_token check (false)").update();

    assertThat(signUpAnaIn("es")).isEqualTo(500);
    assertThat(mailedToAna()).isEmpty();
  }

  private static List<String> mailedToAna() {
    return Mailpit.messages().stream()
        .filter(mail -> mail.to().getFirst().address().equals("ana@example.com"))
        .map(Mailpit.Message::subject)
        .toList();
  }

  private int signUpAnaIn(String scaffold) {
    return post(
        "/auth/sign-up",
        """
        {"email":"ana@example.com","password":"piedra-y-oro","scaffold":"%s"}
        """
            .formatted(scaffold));
  }

  private int post(String path, String body) {
    return mvc.post()
        .uri(path)
        .contentType(MediaType.APPLICATION_JSON)
        .content(body)
        .exchange()
        .getResponse()
        .getStatus();
  }
}
