package com.emm.mygame.backend.account.application.resetpassword;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.NewPassword;
import org.junit.jupiter.api.Test;

class ResetPasswordCommandTest {

  @Test
  void prints_neither_its_token_nor_its_password() {
    var command = new ResetPasswordCommand("reset-link-token", NewPassword.of("acero-y-trigo"));

    assertThat(command).asString().doesNotContain("reset-link-token", "acero-y-trigo");
  }
}
