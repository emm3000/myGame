package com.emm.mygame.backend.account.application.resendverificationmail;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryAccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.InMemoryTokenGenerator;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.VerificationLink;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResendVerificationMailTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final TokenDigest EARLIER_LINK = TokenDigest.of("earlier-link-token");
  private static final TokenDigest NEW_LINK = TokenDigest.of("new-link-token");
  private static final Instant SIGNED_UP_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant ASKED_AT = SIGNED_UP_AT.plus(Duration.ofHours(1));

  private final AccountTokenRepository accountTokens = new InMemoryAccountTokenRepository();
  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();

  @Test
  void answers_the_new_link_and_who_reads_it() {
    signAnaUp(null);

    assertThat(resend())
        .contains(
            new VerificationLink("ana@example.com", Scaffold.ES, new Token("new-link-token")));
  }

  @Test
  void stores_the_new_links_token_for_a_day() {
    signAnaUp(null);

    resend();

    AccountToken issued = accountTokens.find(NEW_LINK).orElseThrow();
    assertThat(issued.kind()).isEqualTo(AccountTokenKind.VERIFY);
    assertThat(issued.expiresAt()).isEqualTo(ASKED_AT.plus(Duration.ofDays(1)));
  }

  @Test
  void drops_the_earlier_links_token() {
    signAnaUp(null);

    resend();

    assertThat(accountTokens.find(EARLIER_LINK)).isEmpty();
  }

  @Test
  void answers_no_link_to_a_verified_player() {
    signAnaUp(SIGNED_UP_AT);

    assertThat(resend()).isEmpty();
  }

  @Test
  void issues_no_token_to_a_verified_player() {
    signAnaUp(SIGNED_UP_AT);

    resend();

    assertThat(accountTokens.find(NEW_LINK)).isEmpty();
    assertThat(accountTokens.find(EARLIER_LINK)).isPresent();
  }

  private void signAnaUp(Instant emailVerifiedAt) {
    players.register(new Player(ANA, "ana@example.com", Scaffold.ES, 0, emailVerifiedAt));
    accountTokens.save(
        AccountToken.issuedAt(SIGNED_UP_AT, EARLIER_LINK, ANA, AccountTokenKind.VERIFY));
  }

  private Optional<VerificationLink> resend() {
    var resendVerificationMail =
        new ResendVerificationMail(
            players,
            accountTokens,
            new InMemoryTokenGenerator("new-link-token"),
            Clock.fixed(ASKED_AT, ZoneOffset.UTC));
    return resendVerificationMail.execute(new ResendVerificationMailCommand(ANA));
  }
}
