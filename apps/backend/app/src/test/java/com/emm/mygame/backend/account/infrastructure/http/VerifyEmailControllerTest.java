package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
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
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
class VerifyEmailControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final AccountTokenRepository accountTokens;
  private final PlayerRepository players;

  VerifyEmailControllerTest(
      MockMvcTester mvc,
      JdbcClient jdbc,
      AccountTokenRepository accountTokens,
      PlayerRepository players) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.accountTokens = accountTokens;
    this.players = players;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void send_ana_a_link() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    accountTokens.save(
        new AccountToken(
            TokenDigest.of("verify-link-token"),
            AccountRows.ANA,
            AccountTokenKind.VERIFY,
            NOW.plus(Duration.ofHours(1)),
            null));
  }

  @Test
  void a_live_link_answers_204_with_no_body() {
    assertThat(verify("verify-link-token")).hasStatus(204).hasBodyTextEqualTo("");
  }

  @Test
  void a_live_link_stores_the_verified_instant() {
    verify("verify-link-token");

    assertThat(players.find(AccountRows.ANA).orElseThrow().emailVerifiedAt()).contains(NOW);
  }

  @Test
  void an_unknown_token_answers_400_token_invalid() {
    assertThat(verify("a-token-nobody-was-sent"))
        .hasStatus(400)
        .hasBodyTextEqualTo("{\"kind\":\"TokenInvalid\"}");
  }

  private MvcTestResult verify(String token) {
    return mvc.post()
        .uri("/auth/verify-email")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"" + token + "\"}")
        .exchange();
  }
}
