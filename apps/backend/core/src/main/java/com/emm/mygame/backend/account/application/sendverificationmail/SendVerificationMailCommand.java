package com.emm.mygame.backend.account.application.sendverificationmail;

import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record SendVerificationMailCommand(String email, Scaffold scaffold, Token token) {

  @Override
  public String toString() {
    return "SendVerificationMailCommand[scaffold=" + scaffold + ", email=redacted, token=redacted]";
  }
}
