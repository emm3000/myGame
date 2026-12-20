package com.emm.mygame.backend.account;

import com.emm.mygame.backend.account.domain.PlayerId;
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
            values (:id, 'ana@example.com', 'x', '2026-12-20T08:00:00Z', :scaffold::scaffold)
            """)
        .param("id", id.value())
        .param("scaffold", scaffold)
        .update();
  }
}
