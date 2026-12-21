package com.emm.mygame.backend.account.domain;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryAccountTokenRepository implements AccountTokenRepository {

  private final Map<TokenDigest, AccountToken> tokens = new HashMap<>();

  @Override
  public Optional<PlayerId> findPlayerId(TokenDigest digest) {
    return find(digest).map(AccountToken::playerId);
  }

  @Override
  public Optional<AccountToken> find(TokenDigest digest) {
    return Optional.ofNullable(tokens.get(digest)).map(InMemoryAccountTokenRepository::copyOf);
  }

  @Override
  public void issue(AccountToken token, Instant now) {
    tokens.values().removeIf(earlier -> earlier.isReplacedBy(token, now));
    save(token);
  }

  @Override
  public void save(AccountToken token) {
    tokens.put(token.digest(), copyOf(token));
  }

  private static AccountToken copyOf(AccountToken token) {
    return new AccountToken(
        token.digest(),
        token.playerId(),
        token.kind(),
        token.expiresAt(),
        token.usedAt().orElse(null));
  }
}
