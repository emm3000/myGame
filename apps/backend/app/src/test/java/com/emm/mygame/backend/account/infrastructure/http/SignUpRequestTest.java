package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SignUpRequestTest {

  @Test
  void prints_neither_its_email_nor_its_password() {
    assertThat(new SignUpRequest("ana@example.com", "piedra-y-oro", "es"))
        .asString()
        .doesNotContain("ana@example.com", "piedra-y-oro");
  }
}
