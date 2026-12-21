package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public abstract class PasswordHasherContractTest {

  private static final String PASSWORD = "a-test-password";

  protected abstract PasswordHasher passwords();

  @Test
  void matches_the_password_a_hash_was_made_from() {
    PasswordHash stored = passwords().hashOf(PASSWORD);

    assertThat(passwords().matches(stored, PASSWORD)).isTrue();
  }

  @Test
  void refuses_another_password() {
    PasswordHash stored = passwords().hashOf(PASSWORD);

    assertThat(passwords().matches(stored, "another-test-password")).isFalse();
  }

  @Test
  void hashes_one_password_to_a_new_hash_each_time() {
    assertThat(passwords().hashOf(PASSWORD).equals(passwords().hashOf(PASSWORD))).isFalse();
  }

  @Test
  void refuses_any_password_when_no_hash_is_stored() {
    assertThat(passwords().matchesDecoy(PASSWORD)).isFalse();
  }
}
