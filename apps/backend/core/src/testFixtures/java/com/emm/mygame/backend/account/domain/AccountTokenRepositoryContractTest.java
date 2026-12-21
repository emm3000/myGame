package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class AccountTokenRepositoryContractTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));

  private static final Instant DAWN = Instant.parse("2026-12-20T08:00:00Z");
  private static final TokenDigest VERIFY_LINK = TokenDigest.of("verify-link-token");

  protected abstract AccountTokenRepository accountTokens();

  protected abstract void register(PlayerId id);

  @BeforeEach
  void register_ana() {
    register(ANA);
  }

  @Test
  void finds_a_saved_token_with_every_field() {
    AccountToken verifyToken = verifyToken();
    accountTokens().save(verifyToken);

    assertThat(accountTokens().find(VERIFY_LINK))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(verifyToken);
  }

  @Test
  void finds_no_token_it_never_saved() {
    accountTokens().save(verifyToken());

    assertThat(accountTokens().find(TokenDigest.of("forged-link-token"))).isEmpty();
  }

  @Test
  void finds_the_player_a_token_was_sent_to() {
    accountTokens().save(verifyToken());

    assertThat(accountTokens().findPlayerId(VERIFY_LINK)).contains(ANA);
  }

  @Test
  void finds_no_player_for_a_token_it_never_saved() {
    accountTokens().save(verifyToken());

    assertThat(accountTokens().findPlayerId(TokenDigest.of("forged-link-token"))).isEmpty();
  }

  @Test
  void keeps_the_instant_a_token_was_redeemed() {
    accountTokens().save(verifyToken());
    AccountToken found = accountTokens().find(VERIFY_LINK).orElseThrow();
    found.redeem(AccountTokenKind.VERIFY, DAWN);

    accountTokens().save(found);

    assertThat(accountTokens().find(VERIFY_LINK).orElseThrow().usedAt()).contains(DAWN);
  }

  @Test
  void keeps_nothing_of_a_redeemed_token_that_is_not_saved() {
    accountTokens().save(verifyToken());

    accountTokens().find(VERIFY_LINK).orElseThrow().redeem(AccountTokenKind.VERIFY, DAWN);

    assertThat(accountTokens().find(VERIFY_LINK).orElseThrow().usedAt()).isEmpty();
  }

  private static AccountToken verifyToken() {
    return new AccountToken(
        VERIFY_LINK, ANA, AccountTokenKind.VERIFY, DAWN.plus(Duration.ofDays(1)), null);
  }
}
