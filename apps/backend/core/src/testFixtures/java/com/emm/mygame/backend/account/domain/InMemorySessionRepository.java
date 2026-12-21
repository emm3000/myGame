package com.emm.mygame.backend.account.domain;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemorySessionRepository implements SessionRepository {

  private final Map<TokenDigest, Session> sessions = new HashMap<>();

  @Override
  public void open(Session session) {
    sessions.put(session.digest(), session);
  }

  @Override
  public Optional<PlayerId> renew(TokenDigest digest, Instant now, Instant expiresAt) {
    Session session = sessions.get(digest);
    if (session == null || !session.expiresAt().isAfter(now)) {
      return Optional.empty();
    }
    sessions.put(digest, new Session(digest, session.playerId(), expiresAt));
    return Optional.of(session.playerId());
  }

  @Override
  public void close(TokenDigest digest) {
    sessions.remove(digest);
  }

  @Override
  public void closeSessionsOf(PlayerId playerId) {
    sessions.values().removeIf(session -> session.playerId().equals(playerId));
  }
}
