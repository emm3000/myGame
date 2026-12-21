package com.emm.mygame.backend.account.application.requestpasswordreset;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RequestPasswordResetCommandTest {

  @Test
  void prints_no_address() {
    var command = new RequestPasswordResetCommand("ana@example.com");

    assertThat(command.toString()).doesNotContain("ana@example.com");
  }
}
