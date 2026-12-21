package com.emm.mygame.backend.account.application.signup;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.EmailAddress;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.Test;

class SignUpCommandTest {

  @Test
  void prints_neither_its_email_nor_its_password() {
    var command =
        new SignUpCommand(
            EmailAddress.of("ana@example.com"), NewPassword.of("piedra-y-oro"), Scaffold.ES);

    assertThat(command).asString().doesNotContain("ana@example.com", "piedra-y-oro");
  }
}
