package com.emm.mygame.backend.account.domain;

public record Token(String value) {

  @Override
  public String toString() {
    return "Token[value=redacted]";
  }
}
