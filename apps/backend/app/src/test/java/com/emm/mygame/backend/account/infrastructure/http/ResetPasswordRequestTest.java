package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ResetPasswordRequestTest {

  @Test
  void prints_neither_its_token_nor_its_password() {
    assertThat(new ResetPasswordRequest("reset-link-token", "acero-y-trigo"))
        .asString()
        .doesNotContain("reset-link-token", "acero-y-trigo");
  }
}
