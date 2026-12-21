package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record ResetLink(String email, Scaffold scaffold, Token token) {

  @Override
  public String toString() {
    return "ResetLink[scaffold=" + scaffold + ", email=redacted, token=redacted]";
  }
}
