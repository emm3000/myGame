package com.emm.mygame.backend.account.infrastructure.security;

import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
class SecureRandomTokenGenerator implements TokenGenerator {

  private static final int TOKEN_BYTES = 32;

  private final SecureRandom random = new SecureRandom();

  @Override
  public Token newToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    return new Token(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
  }
}
