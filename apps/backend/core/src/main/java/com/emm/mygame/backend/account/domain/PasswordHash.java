package com.emm.mygame.backend.account.domain;

public record PasswordHash(String value) {

  @Override
  public String toString() {
    return "PasswordHash[value=redacted]";
  }
}
