package com.emm.mygame.backend.account;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

public final class AccountRows {

  public static final PlayerId ANA = new PlayerId(new UUID(0, 1));

  private AccountRows() {}

  public static void clear(JdbcClient jdbc) {
    jdbc.sql("truncate players cascade").update();
  }

  public static void register(JdbcClient jdbc, PlayerId id, String scaffold) {
    jdbc.sql(
            """
            insert into players (id, email, password_hash, created_at, scaffold)
            values (:id, :id || '@example.com', 'x', '2026-12-20T08:00:00Z', :scaffold::scaffold)
            """)
        .param("id", id.value())
        .param("scaffold", scaffold)
        .update();
  }

  public static void openSession(JdbcClient jdbc, TokenDigest digest, Instant expiresAt) {
    jdbc.sql("insert into sessions (token_digest, player_id, expires_at) values (?, ?, ?)")
        .params(digest.value(), ANA.value(), Timestamp.from(expiresAt))
        .update();
  }

  public static Optional<Instant> sessionExpiry(JdbcClient jdbc, TokenDigest digest) {
    return jdbc.sql("select expires_at from sessions where token_digest = ?")
        .param(digest.value())
        .query(Timestamp.class)
        .optional()
        .map(Timestamp::toInstant);
  }
}
