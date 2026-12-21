package com.emm.mygame.backend.account.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.Mailpit;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
class ResentLinkTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;

  ResentLinkTest(MockMvcTester mvc, JdbcClient jdbc) {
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
  void sign_ana_in() {
    Mailpit.empty();
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
  }

  @Test
  void the_token_in_the_mails_link_verifies_the_email() {
    String mailed = tokenOfTheResentLink();

    assertThat(verify(mailed).getResponse().getStatus()).isEqualTo(204);
  }

  @Test
  void the_token_mailed_before_it_is_refused() {
    String earlier = tokenOfTheResentLink();
    Mailpit.empty();
    tokenOfTheResentLink();

    assertThat(verify(earlier).getResponse().getStatus()).isEqualTo(400);
  }

  private String tokenOfTheResentLink() {
    MvcTestResult resent =
        mvc.post()
            .uri("/auth/verify-email/resend")
            .cookie(new Cookie("session", "phone-session"))
            .exchange();
    assertThat(resent.getResponse().getStatus()).isEqualTo(204);

    return Mailpit.messages().getFirst().verifyToken();
  }

  private MvcTestResult verify(String token) {
    return mvc.post()
        .uri("/auth/verify-email")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"" + token + "\"}")
        .exchange();
  }
}
