package com.emm.mygame.backend.account.application.requestpasswordreset;

public record RequestPasswordResetCommand(String email) {

  @Override
  public String toString() {
    return "RequestPasswordResetCommand[email=redacted]";
  }
}
