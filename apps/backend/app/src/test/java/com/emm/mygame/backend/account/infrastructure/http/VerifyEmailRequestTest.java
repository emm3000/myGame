package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VerifyEmailRequestTest {

  @Test
  void never_prints_its_token() {
    assertThat(new VerifyEmailRequest("verify-link-token"))
        .asString()
        .doesNotContain("verify-link-token");
  }
}
