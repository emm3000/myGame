package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.Test;

class ResetLinkTest {

  @Test
  void prints_neither_the_address_nor_the_token() {
    var link = new ResetLink("ana@example.com", Scaffold.ES, new Token("link-token"));

    assertThat(link.toString()).doesNotContain("ana@example.com", "link-token");
  }
}
