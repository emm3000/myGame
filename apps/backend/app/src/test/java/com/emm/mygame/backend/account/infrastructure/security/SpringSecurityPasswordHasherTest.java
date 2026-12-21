package com.emm.mygame.backend.account.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class SpringSecurityPasswordHasherTest {

  private final AcceptingEncoder encoder = new AcceptingEncoder();
  private final SpringSecurityPasswordHasher passwords = new SpringSecurityPasswordHasher(encoder);

  @Test
  void makes_the_decoy_before_any_password_is_checked() {
    assertThat(encoder.written).containsExactly("hash-1");
  }

  @Test
  void checks_each_password_with_no_stored_hash_once_against_the_same_decoy() {
    passwords.matchesDecoy("a-test-password");
    passwords.matchesDecoy("another-test-password");

    assertThat(encoder.checked).containsExactly("hash-1", "hash-1");
  }

  @Test
  void refuses_a_password_the_decoy_would_match() {
    assertThat(passwords.matchesDecoy("a-test-password")).isFalse();
  }

  private static class AcceptingEncoder implements PasswordEncoder {

    private final List<String> written = new ArrayList<>();
    private final List<String> checked = new ArrayList<>();

    @Override
    public String encode(CharSequence password) {
      written.add("hash-" + (written.size() + 1));
      return written.getLast();
    }

    @Override
    public boolean matches(CharSequence password, String hash) {
      checked.add(hash);
      return true;
    }
  }
}
