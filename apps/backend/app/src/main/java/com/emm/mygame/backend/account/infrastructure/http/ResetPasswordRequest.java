package com.emm.mygame.backend.account.infrastructure.http;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

record ResetPasswordRequest(@NotEmpty String token, @NotNull String password) {

  @Override
  public String toString() {
    return "ResetPasswordRequest[token=redacted, password=redacted]";
  }
}
