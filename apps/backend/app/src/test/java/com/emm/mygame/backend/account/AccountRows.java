package com.emm.mygame.backend.account;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Locale;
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
    Scaffold chosen = Scaffold.valueOf(scaffold.toUpperCase(Locale.ROOT));
    register(jdbc, new Player(id, id.value() + "@example.com", chosen, 0, null));
  }

  public static void register(JdbcClient jdbc, Player player) {
    jdbc.sql(
            """
            insert into players (id, email, password_hash, created_at, scaffold, scaffold_version)
            values (:id, :email, 'x', '2026-12-20T08:00:00Z', :scaffold::scaffold, :scaffoldVersion)
            """)
        .param("id", player.id().value())
        .param("email", player.email())
        .param("scaffold", player.scaffold().name().toLowerCase(Locale.ROOT))
        .param("scaffoldVersion", player.scaffoldVersion())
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
