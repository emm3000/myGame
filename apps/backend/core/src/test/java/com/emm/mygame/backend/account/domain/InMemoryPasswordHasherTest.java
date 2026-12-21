package com.emm.mygame.backend.account.domain;

class InMemoryPasswordHasherTest extends PasswordHasherContractTest {

  private final PasswordHasher passwords = new InMemoryPasswordHasher();

  @Override
  protected PasswordHasher passwords() {
    return passwords;
  }
}
