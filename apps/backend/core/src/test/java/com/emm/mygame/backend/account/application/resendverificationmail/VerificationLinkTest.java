package com.emm.mygame.backend.account.application.resendverificationmail;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.Test;

class VerificationLinkTest {

  @Test
  void prints_neither_the_address_nor_the_token() {
    var link = new VerificationLink("ana@example.com", Scaffold.ES, new Token("link-token"));

    assertThat(link.toString()).doesNotContain("ana@example.com", "link-token");
  }
}
