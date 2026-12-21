package com.emm.mygame.backend.account.application.checkpassword;

public record CheckPasswordCommand(String email, String password) {

  @Override
  public String toString() {
    return "CheckPasswordCommand[email=redacted, password=redacted]";
  }
}
