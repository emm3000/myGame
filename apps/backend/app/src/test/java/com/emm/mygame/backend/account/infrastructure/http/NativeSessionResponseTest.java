package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NativeSessionResponseTest {

  @Test
  void prints_neither_its_token_nor_the_email() {
    var ana = new Player(new PlayerId(new UUID(0, 1)), "ana@example.com", Scaffold.ES, 0, null);

    assertThat(
            new NativeSessionResponse("new-session", PlayerResponse.of(ana, ChromePhase.SCAFFOLD)))
        .asString()
        .doesNotContain("new-session", "ana@example.com");
  }
}
