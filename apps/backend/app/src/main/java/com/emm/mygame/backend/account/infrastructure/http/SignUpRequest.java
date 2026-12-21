package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.signup.SignUpCommand;
import com.emm.mygame.backend.account.domain.EmailAddress;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Locale;

@JsonIgnoreProperties(ignoreUnknown = true)
record SignUpRequest(
    @NotNull String email,
    @NotNull String password,
    @NotNull @Pattern(regexp = "es|none") String scaffold) {

  SignUpCommand toCommand() {
    return new SignUpCommand(
        EmailAddress.of(email),
        NewPassword.of(password),
        Scaffold.valueOf(scaffold.toUpperCase(Locale.ROOT)));
  }

  @Override
  public String toString() {
    return "SignUpRequest[email=redacted, password=redacted, scaffold=" + scaffold + "]";
  }
}
