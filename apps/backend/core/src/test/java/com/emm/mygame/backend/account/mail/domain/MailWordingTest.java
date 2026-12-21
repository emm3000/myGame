package com.emm.mygame.backend.account.mail.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MailWordingTest {

  @Test
  void never_prints_its_text() {
    assertThat(new MailWording("Confirm your email", "https://townword.example/link"))
        .hasToString("MailWording[subject=Confirm your email, text=redacted]");
  }
}
