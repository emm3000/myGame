package com.emm.mygame.backend.account.application.signin;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerCredentials;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SignInCommandTest {

  @Test
  void prints_neither_its_email_nor_its_password_hash() {
    var ana = new Player(new PlayerId(new UUID(0, 1)), "ana@example.com", Scaffold.ES, 0, null);
    var checked = new PlayerCredentials(ana, new PasswordHash("checked-hash"));

    assertThat(new SignInCommand(checked))
        .asString()
        .doesNotContain("ana@example.com", "checked-hash");
  }
}
