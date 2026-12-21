package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

class SessionAuthenticationManager implements AuthenticationManager {

  private final SessionRepository sessions;
  private final Clock clock;

  SessionAuthenticationManager(SessionRepository sessions, Clock clock) {
    this.sessions = sessions;
    this.clock = clock;
  }

  @Override
  public Authentication authenticate(Authentication asked) {
    TokenDigest digest = (TokenDigest) asked.getPrincipal();
    Instant now = clock.instant();
    Instant expiresAt = now.plus(Session.LIFETIME);
    return sessions
        .renew(digest, now, expiresAt)
        .map(playerId -> new Session(digest, playerId, expiresAt))
        .map(session -> new PreAuthenticatedAuthenticationToken(session, null, List.of()))
        .orElseThrow(() -> new BadCredentialsException("no live session"));
  }
}
