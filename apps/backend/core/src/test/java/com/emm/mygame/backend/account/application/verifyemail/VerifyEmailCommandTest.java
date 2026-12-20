package com.emm.mygame.backend.account.application.verifyemail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VerifyEmailCommandTest {

  @Test
  void never_prints_its_token() {
    assertThat(new VerifyEmailCommand("verify-link-token"))
        .asString()
        .doesNotContain("verify-link-token");
  }
}
