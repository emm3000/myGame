package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ChangeScaffoldRequestTest {

  @Test
  void prints_no_value_it_was_sent() {
    assertThat(new ChangeScaffoldRequest("sent-scaffold"))
        .asString()
        .doesNotContain("sent-scaffold");
  }
}
