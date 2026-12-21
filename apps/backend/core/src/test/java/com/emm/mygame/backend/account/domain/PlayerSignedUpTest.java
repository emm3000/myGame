package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.Test;

class PlayerSignedUpTest {

  @Test
  void prints_neither_the_email_nor_the_token() {
    var event = new PlayerSignedUp("ana@example.com", Scaffold.ES, new Token("link-token"));

    assertThat(event.toString()).doesNotContain("ana@example.com", "link-token");
  }
}
