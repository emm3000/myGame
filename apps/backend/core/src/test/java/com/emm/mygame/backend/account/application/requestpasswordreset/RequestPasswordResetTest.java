package com.emm.mygame.backend.account.application.requestpasswordreset;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryAccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.InMemoryTokenGenerator;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.ResetLink;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestPasswordResetTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final TokenDigest EARLIER_RESET = TokenDigest.of("earlier-reset-token");
  private static final TokenDigest UNUSED_VERIFY = TokenDigest.of("unused-verify-token");
  private static final TokenDigest NEW_RESET = TokenDigest.of("new-reset-token");
  private static final Instant SIGNED_UP_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant ASKED_AT = SIGNED_UP_AT.plus(Duration.ofMinutes(30));

  private final AccountTokenRepository accountTokens = new InMemoryAccountTokenRepository();
  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();

  @Test
  void answers_the_link_and_who_reads_it_for_an_email_in_another_letter_case() {
    signAnaUp(SIGNED_UP_AT);

    assertThat(requestFor("ANA@example.com"))
        .contains(new ResetLink("ana@example.com", Scaffold.ES, new Token("new-reset-token")));
  }

  @Test
  void stores_a_reset_token_for_an_hour() {
    signAnaUp(SIGNED_UP_AT);

    requestFor("ana@example.com");

    AccountToken issued = accountTokens.find(NEW_RESET).orElseThrow();
    assertThat(issued.kind()).isEqualTo(AccountTokenKind.RESET);
    assertThat(issued.expiresAt()).isEqualTo(ASKED_AT.plus(Duration.ofHours(1)));
  }

  @Test
  void drops_the_earlier_reset_token() {
    signAnaUp(SIGNED_UP_AT);

    requestFor("ana@example.com");

    assertThat(accountTokens.find(EARLIER_RESET)).isEmpty();
  }

  @Test
  void keeps_an_unused_verify_token() {
    signAnaUp(SIGNED_UP_AT);

    requestFor("ana@example.com");

    assertThat(accountTokens.find(UNUSED_VERIFY)).isPresent();
  }

  @Test
  void answers_no_link_for_an_email_nobody_registered() {
    assertThat(requestFor("bruno@example.com")).isEmpty();
  }

  @Test
  void issues_no_token_for_an_email_nobody_registered() {
    signAnaUp(SIGNED_UP_AT);

    requestFor("bruno@example.com");

    assertThat(accountTokens.find(NEW_RESET)).isEmpty();
  }

  @Test
  void answers_no_link_for_an_unverified_email() {
    signAnaUp(null);

    assertThat(requestFor("ana@example.com")).isEmpty();
  }

  @Test
  void issues_no_token_for_an_unverified_email() {
    signAnaUp(null);

    requestFor("ana@example.com");

    assertThat(accountTokens.find(NEW_RESET)).isEmpty();
  }

  private void signAnaUp(Instant emailVerifiedAt) {
    players.register(new Player(ANA, "ana@example.com", Scaffold.ES, 0, emailVerifiedAt));
    accountTokens.save(
        AccountToken.issuedAt(SIGNED_UP_AT, EARLIER_RESET, ANA, AccountTokenKind.RESET));
    accountTokens.save(
        AccountToken.issuedAt(SIGNED_UP_AT, UNUSED_VERIFY, ANA, AccountTokenKind.VERIFY));
  }

  private Optional<ResetLink> requestFor(String email) {
    var requestPasswordReset =
        new RequestPasswordReset(
            players,
            accountTokens,
            new InMemoryTokenGenerator("new-reset-token"),
            Clock.fixed(ASKED_AT, ZoneOffset.UTC));
    return requestPasswordReset.execute(new RequestPasswordResetCommand(email));
  }
}
