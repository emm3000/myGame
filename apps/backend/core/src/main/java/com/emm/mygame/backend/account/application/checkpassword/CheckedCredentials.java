package com.emm.mygame.backend.account.application.checkpassword;

import com.emm.mygame.backend.account.domain.PlayerCredentials;

public final class CheckedCredentials {

  private final PlayerCredentials credentials;

  CheckedCredentials(PlayerCredentials credentials) {
    this.credentials = credentials;
  }

  public PlayerCredentials credentials() {
    return credentials;
  }
}
