package com.emm.mygame.backend.account.domain;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

public class InMemoryTokenGenerator implements TokenGenerator {

  private final Queue<String> values;

  public InMemoryTokenGenerator(String... values) {
    this.values = new ArrayDeque<>(List.of(values));
  }

  @Override
  public Token newToken() {
    return new Token(values.remove());
  }
}
