package com.emm.mygame.backend.account.infrastructure.http;

record VerifyEmailRequest(String token) {

  @Override
  public String toString() {
    return "VerifyEmailRequest[token=redacted]";
  }
}
