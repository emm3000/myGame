package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PlayerResponseTest {

  private static final PlayerResponse ANA =
      PlayerResponse.of(
          new Player(new PlayerId(new UUID(0, 1)), "Ana@example.com", Scaffold.ES, 3, null),
          ChromePhase.BOTH);

  @Test
  void is_written_with_its_fields_in_the_order_hono_writes_them() {
    assertThat(new JsonMapper().writeValueAsString(ANA))
        .isEqualTo(
            """
            {"id":"00000000-0000-0000-0000-000000000001","email":"Ana@example.com",\
            "emailVerified":false,"scaffold":"es","scaffoldVersion":3,"chromePhase":"both"}\
            """);
  }

  @Test
  void never_prints_the_email() {
    assertThat(ANA.toString()).doesNotContain("Ana@");
  }
}
