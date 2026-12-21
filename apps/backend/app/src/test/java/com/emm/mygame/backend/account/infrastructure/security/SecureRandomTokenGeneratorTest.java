package com.emm.mygame.backend.account.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.TokenGenerator;
import org.junit.jupiter.api.Test;

class SecureRandomTokenGeneratorTest {

  private final TokenGenerator tokens = new SecureRandomTokenGenerator();

  @Test
  void a_token_is_43_characters_of_base64url() {
    assertThat(tokens.newToken().value()).matches("[A-Za-z0-9_-]{43}");
  }

  @Test
  void two_tokens_are_never_equal() {
    assertThat(tokens.newToken()).isNotEqualTo(tokens.newToken());
  }
}
