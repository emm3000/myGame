package com.emm.mygame.backend.account.domain;

import java.time.Instant;
import java.util.Optional;

public interface SessionRepository {

  Optional<PlayerId> renew(TokenDigest digest, Instant now, Instant expiresAt);

  void close(TokenDigest digest);
}
