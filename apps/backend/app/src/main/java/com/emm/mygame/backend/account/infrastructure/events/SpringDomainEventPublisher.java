package com.emm.mygame.backend.account.infrastructure.events;

import com.emm.mygame.backend.account.domain.DomainEventPublisher;
import com.emm.mygame.backend.account.domain.PlayerSignedUp;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
class SpringDomainEventPublisher implements DomainEventPublisher {

  private final ApplicationEventPublisher publisher;

  SpringDomainEventPublisher(ApplicationEventPublisher publisher) {
    this.publisher = publisher;
  }

  @Override
  public void publish(PlayerSignedUp event) {
    publisher.publishEvent(event);
  }
}
