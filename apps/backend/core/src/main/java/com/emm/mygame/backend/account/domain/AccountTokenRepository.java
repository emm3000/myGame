package com.emm.mygame.backend.account.domain;

import java.util.Optional;

public interface AccountTokenRepository {

  Optional<AccountToken> find(TokenDigest digest);

  void save(AccountToken token);
}
