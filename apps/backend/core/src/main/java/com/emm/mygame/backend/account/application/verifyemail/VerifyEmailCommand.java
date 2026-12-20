package com.emm.mygame.backend.account.application.verifyemail;

public record VerifyEmailCommand(String token) {

  @Override
  public String toString() {
    return "VerifyEmailCommand[token=redacted]";
  }
}
