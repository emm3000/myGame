package com.emm.mygame.backend.account.application.verifyemail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest
class VerifyEmailTransactionTest extends SharedPostgres {

  private static final TokenDigest VERIFY_LINK = TokenDigest.of("verify-link-token");
  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

  @TestBean private Clock clock;

  private final VerifyEmail verifyEmail;
  private final AccountTokenRepository accountTokens;
  private final JdbcClient jdbc;

  VerifyEmailTransactionTest(
      VerifyEmail verifyEmail, AccountTokenRepository accountTokens, JdbcClient jdbc) {
    this.verifyEmail = verifyEmail;
    this.accountTokens = accountTokens;
    this.jdbc = jdbc;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void refuse_every_verified_player() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    accountTokens.save(
        new AccountToken(
            VERIFY_LINK,
            AccountRows.ANA,
            AccountTokenKind.VERIFY,
            NOW.plus(Duration.ofHours(1)),
            null));
    jdbc.sql("alter table players add constraint no_verified check (email_verified_at is null)")
        .update();
  }

  @AfterEach
  void accept_verified_players() {
    jdbc.sql("alter table players drop constraint no_verified").update();
  }

  @Test
  void a_failure_after_the_token_is_redeemed_leaves_it_unused() {
    assertThatThrownBy(() -> verifyEmail.execute(new VerifyEmailCommand("verify-link-token")))
        .isInstanceOf(DataIntegrityViolationException.class);

    assertThat(accountTokens.find(VERIFY_LINK).orElseThrow().usedAt()).isEmpty();
  }
}
