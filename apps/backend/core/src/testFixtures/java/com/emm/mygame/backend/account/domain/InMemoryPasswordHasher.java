package com.emm.mygame.backend.account.domain;

import java.util.HashMap;
import java.util.Map;

public class InMemoryPasswordHasher implements PasswordHasher {

  private final Map<PasswordHash, String> passwords = new HashMap<>();

  @Override
  public PasswordHash hashOf(String password) {
    var hash = new PasswordHash("hash-" + (passwords.size() + 1));
    passwords.put(hash, password);
    return hash;
  }

  @Override
  public boolean matches(PasswordHash stored, String password) {
    return password.equals(passwords.get(stored));
  }

  @Override
  public boolean matchesDecoy(String password) {
    return false;
  }
}
