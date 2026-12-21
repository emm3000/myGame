package com.emm.mygame.backend.account.mail.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MailTest {

  @Test
  void never_prints_its_recipient_or_its_text() {
    assertThat(new Mail("ana@example.com", "Confirm your email", "https://townword.example/link"))
        .hasToString("Mail[subject=Confirm your email, to=redacted, text=redacted]");
  }
}
