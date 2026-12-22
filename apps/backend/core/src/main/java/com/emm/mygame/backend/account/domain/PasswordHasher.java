package com.emm.mygame.backend.account.domain;

public interface PasswordHasher {

  PasswordHash hash(String password);

  boolean matches(PasswordHash stored, String password);

  boolean matchesDecoy(String password);
}
