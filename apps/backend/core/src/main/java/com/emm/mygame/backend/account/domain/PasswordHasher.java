package com.emm.mygame.backend.account.domain;

public interface PasswordHasher {

  PasswordHash hashOf(String password);

  boolean matches(PasswordHash stored, String password);

  boolean matchesDecoy(String password);
}
