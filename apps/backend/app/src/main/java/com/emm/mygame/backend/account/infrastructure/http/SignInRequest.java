package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.checkpassword.CheckPasswordCommand;
import com.emm.mygame.backend.account.domain.EmailAddress;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@JsonIgnoreProperties(ignoreUnknown = true)
record SignInRequest(
    @NotNull @Pattern(regexp = EmailAddress.PATTERN) String email, @NotEmpty String password) {

  CheckPasswordCommand toCommand() {
    return new CheckPasswordCommand(email, password);
  }

  @Override
  public String toString() {
    return "SignInRequest[email=redacted, password=redacted]";
  }
}
