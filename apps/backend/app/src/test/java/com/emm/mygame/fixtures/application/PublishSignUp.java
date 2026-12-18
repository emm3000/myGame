package com.emm.mygame.fixtures.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublishSignUp {

  private final ApplicationEventPublisher publisher;

  public PublishSignUp(ApplicationEventPublisher publisher) {
    this.publisher = publisher;
  }

  @Transactional
  public void execute(String command) {
    publisher.publishEvent(command);
  }
}
