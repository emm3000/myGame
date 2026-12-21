package com.emm.mygame.backend.account.domain;

public interface DomainEventPublisher {

  void publish(PlayerSignedUp event);
}
