package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class InMemoryTokenGeneratorTest {

  @Test
  void hands_out_the_named_tokens_in_order() {
    var tokens = new InMemoryTokenGenerator("session-token", "verify-link-token");

    assertThat(tokens.newToken()).isEqualTo(new Token("session-token"));
    assertThat(tokens.newToken()).isEqualTo(new Token("verify-link-token"));
  }
}
