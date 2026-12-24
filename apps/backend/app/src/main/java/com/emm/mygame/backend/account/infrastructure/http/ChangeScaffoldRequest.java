package com.emm.mygame.backend.account.infrastructure.http;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record ChangeScaffoldRequest(@NotNull @Pattern(regexp = "es|none") String scaffold) {

  @Override
  public String toString() {
    return "ChangeScaffoldRequest[scaffold=redacted]";
  }
}
