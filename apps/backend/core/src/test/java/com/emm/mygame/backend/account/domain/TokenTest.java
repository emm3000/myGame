package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TokenTest {

  @Test
  void never_prints_its_value() {
    assertThat(new Token("session-token")).asString().doesNotContain("session-token");
  }
}
