package com.emm.mygame.backend.account.infrastructure.http;

record NativeSessionResponse(String token, PlayerResponse player) {

  @Override
  public String toString() {
    return "NativeSessionResponse[token=redacted, player=" + player + "]";
  }
}
