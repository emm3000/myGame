package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordHashTest {

  @Test
  void never_prints_its_value() {
    assertThat(new PasswordHash("a-test-hash").toString()).doesNotContain("a-test-hash");
  }
}
