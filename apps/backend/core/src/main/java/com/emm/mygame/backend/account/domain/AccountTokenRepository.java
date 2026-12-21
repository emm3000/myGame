package com.emm.mygame.backend.account.domain;

import java.time.Instant;
import java.util.Optional;

public interface AccountTokenRepository {

  Optional<PlayerId> findPlayerId(TokenDigest digest);

  Optional<AccountToken> find(TokenDigest digest);

  void issue(AccountToken token, Instant now);

  void save(AccountToken token);
}
