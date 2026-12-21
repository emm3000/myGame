package com.emm.mygame.backend.account.infrastructure.http;

import jakarta.validation.constraints.NotEmpty;

record VerifyEmailRequest(@NotEmpty String token) {

  @Override
  public String toString() {
    return "VerifyEmailRequest[token=redacted]";
  }
}
