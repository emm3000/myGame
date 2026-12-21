package com.emm.mygame.backend.account.domain;

import java.util.ArrayList;
import java.util.List;

public class InMemoryDomainEventPublisher implements DomainEventPublisher {

  private final List<PlayerSignedUp> published = new ArrayList<>();

  @Override
  public void publish(PlayerSignedUp event) {
    published.add(event);
  }

  public List<PlayerSignedUp> published() {
    return List.copyOf(published);
  }
}
