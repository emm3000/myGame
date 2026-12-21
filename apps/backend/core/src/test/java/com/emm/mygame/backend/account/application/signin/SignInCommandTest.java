package com.emm.mygame.backend.account.application.signin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SignInCommandTest {

  @Test
  void prints_neither_its_email_nor_its_password() {
    assertThat(new SignInCommand("ana@example.com", "piedra-y-oro"))
        .asString()
        .doesNotContain("ana@example.com", "piedra-y-oro");
  }
}
