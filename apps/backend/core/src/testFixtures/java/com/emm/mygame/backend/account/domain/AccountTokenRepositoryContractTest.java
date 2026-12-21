package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class AccountTokenRepositoryContractTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Instant DAWN = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant IN_AN_HOUR = DAWN.plus(Duration.ofHours(1));
  private static final TokenDigest VERIFY_LINK = TokenDigest.of("verify-link-token");
  private static final TokenDigest EARLIER_LINK = TokenDigest.of("earlier-link-token");

  protected abstract AccountTokenRepository accountTokens();

  protected abstract void register(PlayerId id);

  @BeforeEach
  void register_the_players() {
    register(ANA);
    register(BRUNO);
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

  @Test
  void keeps_an_issued_token() {
    accountTokens().issue(verifyToken(), DAWN);

    assertThat(accountTokens().find(VERIFY_LINK)).isPresent();
  }

  @Test
  void a_new_token_replaces_one_of_its_kind() {
    accountTokens().save(earlierToken(ANA, AccountTokenKind.VERIFY, IN_AN_HOUR, null));

    accountTokens().issue(verifyToken(), DAWN);

    assertThat(accountTokens().find(EARLIER_LINK)).isEmpty();
  }

  @Test
  void a_new_token_replaces_a_used_one_of_the_other_kind() {
    accountTokens().save(earlierToken(ANA, AccountTokenKind.RESET, IN_AN_HOUR, DAWN));

    accountTokens().issue(verifyToken(), DAWN);

    assertThat(accountTokens().find(EARLIER_LINK)).isEmpty();
  }

  @Test
  void a_new_token_replaces_one_of_the_other_kind_at_its_expiry_instant() {
    accountTokens().save(earlierToken(ANA, AccountTokenKind.RESET, DAWN, null));

    accountTokens().issue(verifyToken(), DAWN);

    assertThat(accountTokens().find(EARLIER_LINK)).isEmpty();
  }

  @Test
  void a_new_token_leaves_a_live_one_of_the_other_kind() {
    accountTokens().save(earlierToken(ANA, AccountTokenKind.RESET, DAWN.plusMillis(1), null));

    accountTokens().issue(verifyToken(), DAWN);

    assertThat(accountTokens().find(EARLIER_LINK)).isPresent();
  }

  @Test
  void a_new_token_leaves_every_token_of_another_player() {
    accountTokens().save(earlierToken(BRUNO, AccountTokenKind.VERIFY, DAWN, DAWN));

    accountTokens().issue(verifyToken(), DAWN);

    assertThat(accountTokens().find(EARLIER_LINK)).isPresent();
  }

  private static AccountToken earlierToken(
      PlayerId playerId, AccountTokenKind kind, Instant expiresAt, Instant usedAt) {
    return new AccountToken(EARLIER_LINK, playerId, kind, expiresAt, usedAt);
  }

  private static AccountToken verifyToken() {
    return new AccountToken(
        VERIFY_LINK, ANA, AccountTokenKind.VERIFY, DAWN.plus(Duration.ofDays(1)), null);
  }
}
