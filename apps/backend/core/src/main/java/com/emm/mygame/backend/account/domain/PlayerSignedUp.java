package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record PlayerSignedUp(String email, Scaffold scaffold, Token verifyToken) {

  @Override
  public String toString() {
    return "PlayerSignedUp[scaffold=" + scaffold + ", email=redacted, verifyToken=redacted]";
  }
}
