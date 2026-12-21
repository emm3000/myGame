package com.emm.mygame.backend.account.domain;

import java.util.UUID;

public class InMemoryPlayerIdGenerator implements PlayerIdGenerator {

  private int issued;

  @Override
  public PlayerId newId() {
    issued++;
    return new PlayerId(new UUID(0, issued));
  }
}
