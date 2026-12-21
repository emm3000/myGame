package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.requestpasswordreset.RequestPasswordResetCommand;
import com.emm.mygame.backend.account.domain.EmailAddress;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record RequestPasswordResetRequest(@NotNull @Pattern(regexp = EmailAddress.PATTERN) String email) {

  RequestPasswordResetCommand toCommand() {
    return new RequestPasswordResetCommand(email);
  }

  @Override
  public String toString() {
    return "RequestPasswordResetRequest[email=redacted]";
  }
}
