package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class SessionRepositoryAdapter implements SessionRepository {

  private final SessionJpaRepository sessions;

  SessionRepositoryAdapter(SessionJpaRepository sessions) {
    this.sessions = sessions;
  }

  @Override
  public void open(Session session) {
    sessions.open(session.digest().value(), session.playerId().value(), session.expiresAt());
  }

  @Override
  public Optional<PlayerId> renew(TokenDigest digest, Instant now, Instant expiresAt) {
    return sessions.renew(digest.value(), now, expiresAt).map(PlayerId::new);
  }

  @Override
  public void close(TokenDigest digest) {
    sessions.close(digest.value());
  }

  @Override
  public void closeSessionsOf(PlayerId playerId) {
    sessions.closeSessionsOf(playerId.value());
  }
}
