package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.TokenDigest;

final class AccountTokenMapper {

  private AccountTokenMapper() {}

  static AccountToken toDomain(AccountTokenEntity entity) {
    return new AccountToken(
        new TokenDigest(entity.tokenDigest()),
        new PlayerId(entity.playerId()),
        entity.kind(),
        entity.expiresAt(),
        entity.usedAt());
  }

  static AccountTokenEntity toEntity(AccountToken token) {
    return new AccountTokenEntity(
        token.digest().value(),
        token.playerId().value(),
        token.kind(),
        token.expiresAt(),
        token.usedAt().orElse(null));
  }
}
