package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class AccountTokenRepositoryAdapter implements AccountTokenRepository {

  private final AccountTokenJpaRepository accountTokens;

  AccountTokenRepositoryAdapter(AccountTokenJpaRepository accountTokens) {
    this.accountTokens = accountTokens;
  }

  @Override
  public Optional<PlayerId> findPlayerId(TokenDigest digest) {
    return accountTokens.findPlayerId(digest.value()).map(PlayerId::new);
  }

  @Override
  public Optional<AccountToken> find(TokenDigest digest) {
    return accountTokens.findById(digest.value()).map(AccountTokenMapper::toDomain);
  }

  @Override
  public void save(AccountToken token) {
    accountTokens.save(AccountTokenMapper.toEntity(token));
  }
}
