package com.emm.mygame.backend.account.application.signin;

public record SignInCommand(String email, String password) {

  @Override
  public String toString() {
    return "SignInCommand[email=redacted, password=redacted]";
  }
}
