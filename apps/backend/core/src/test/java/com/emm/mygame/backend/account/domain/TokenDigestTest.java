package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TokenDigestTest {

  @Test
  void is_the_sha_256_of_the_token_in_lowercase_hex() {
    assertThat(TokenDigest.of("verify-link-token").value())
        .isEqualTo("57623a995cbfe3ecc04c7e50de3ffd62b15f9b7ab00dac526b4635b435a5f7ca");
  }
}
