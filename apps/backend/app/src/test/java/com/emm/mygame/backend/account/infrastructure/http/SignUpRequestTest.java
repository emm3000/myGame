package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SignUpRequestTest {

  @Test
  void prints_no_value_it_was_sent() {
    assertThat(new SignUpRequest("ana@example.com", "piedra-y-oro", "sent-scaffold"))
        .asString()
        .doesNotContain("ana@example.com", "piedra-y-oro", "sent-scaffold");
  }
}
