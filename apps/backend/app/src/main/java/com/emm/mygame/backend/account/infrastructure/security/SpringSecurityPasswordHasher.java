package com.emm.mygame.backend.account.infrastructure.security;

import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import java.util.HexFormat;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.security.crypto.password.PasswordEncoder;

class SpringSecurityPasswordHasher implements PasswordHasher {

  private static final int DECOY_PASSWORD_BYTES = 32;

  private final PasswordEncoder encoder;
  private final PasswordHash decoy;

  SpringSecurityPasswordHasher(PasswordEncoder encoder) {
    this.encoder = encoder;
    this.decoy = hashOf(randomPassword());
  }

  @Override
  public PasswordHash hashOf(String password) {
    return new PasswordHash(encoder.encode(password));
  }

  @Override
  public boolean matches(PasswordHash stored, String password) {
    return encoder.matches(password, stored.value());
  }

  @Override
  public boolean matchesDecoy(String password) {
    matches(decoy, password);
    return false;
  }

  private static String randomPassword() {
    byte[] password = KeyGenerators.secureRandom(DECOY_PASSWORD_BYTES).generateKey();
    return HexFormat.of().formatHex(password);
  }
}
