package com.emm.mygame.backend.account.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import com.emm.mygame.backend.account.domain.PasswordHasherContractTest;
import org.junit.jupiter.api.Test;

class PasswordHasherConfigurationTest extends PasswordHasherContractTest {

  private static final PasswordHasher PASSWORDS =
      new PasswordHasherConfiguration().passwordHasher();

  private static final PasswordHash WRITTEN_BY_NODE =
      new PasswordHash(
          "$argon2id$v=19$m=19456,t=2,p=1$mfBKc40LooMrFAVwRAft3w$oxXmaQO39ha3A5h50XF2aGzWR/KwpFoRPfm5IvfW86Y");

  @Override
  protected PasswordHasher passwords() {
    return PASSWORDS;
  }

  @Test
  void writes_the_cost_and_the_sizes_hono_writes() {
    assertThat(PASSWORDS.hashOf("a-test-password").value())
        .matches("\\$argon2id\\$v=19\\$m=19456,t=2,p=1\\$[A-Za-z0-9+/]{22}\\$[A-Za-z0-9+/]{43}");
  }

  @Test
  void matches_the_accented_password_of_a_hash_node_wrote() {
    assertThat(PASSWORDS.matches(WRITTEN_BY_NODE, "contraseña-de-prueba-ñ-😀")).isTrue();
  }

  @Test
  void refuses_another_password_against_a_hash_node_wrote() {
    assertThat(PASSWORDS.matches(WRITTEN_BY_NODE, "contrasena-de-prueba-n-😀")).isFalse();
  }
}
