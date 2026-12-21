package com.emm.mygame.backend.account.domain;

import java.util.Optional;

public interface AccountTokenRepository {

  Optional<PlayerId> findPlayerId(TokenDigest digest);

  Optional<AccountToken> find(TokenDigest digest);

  void save(AccountToken token);
}
