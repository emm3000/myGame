package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.PoolWatchingMailer;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@Import(PoolWatchingMailer.UnreachableMailServer.class)
class ResendVerificationMailControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final TokenDigest EARLIER_LINK = TokenDigest.of("earlier-link-token");
  private static final TokenDigest NEW_LINK = TokenDigest.of("new-link-token");

  @TestBean private Clock clock;
  @TestBean private TokenGenerator tokens;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final AccountTokenRepository accountTokens;
  private final PoolWatchingMailer mailer;

  ResendVerificationMailControllerTest(
      MockMvcTester mvc,
      JdbcClient jdbc,
      AccountTokenRepository accountTokens,
      PoolWatchingMailer mailer) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.accountTokens = accountTokens;
    this.mailer = mailer;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  static TokenGenerator tokens() {
    return () -> new Token("new-link-token");
  }

  @BeforeEach
  void send_ana_a_link() {
    mailer.forgetEarlierSends();
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
    accountTokens.save(
        AccountToken.issuedAt(NOW, EARLIER_LINK, AccountRows.ANA, AccountTokenKind.VERIFY));
  }

  @Test
  void a_mail_that_is_not_sent_leaves_the_new_token_stored() {
    resend();

    assertThat(accountTokens.find(NEW_LINK)).isPresent();
  }

  @Test
  void a_mail_that_is_not_sent_leaves_the_earlier_token_dropped() {
    resend();

    assertThat(accountTokens.find(EARLIER_LINK)).isEmpty();
  }

  @Test
  void no_connection_of_the_pool_is_in_use_while_the_mail_is_sent() {
    resend();

    assertThat(mailer.connectionsInUseAtEachSend()).containsExactly(0);
  }

  @Test
  void a_mail_that_is_not_sent_is_logged_without_its_link_or_its_reader(CapturedOutput output) {
    resend();

    assertThat(output)
        .contains("POST /auth/verify-email/resend 503 MailNotSentException")
        .doesNotContain("new-link-token", "@example.com");
  }

  private MvcTestResult resend() {
    return mvc.post()
        .uri("/auth/verify-email/resend")
        .cookie(new Cookie("session", "phone-session"))
        .exchange();
  }
}
