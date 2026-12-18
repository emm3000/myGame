package com.emm.mygame.fixtures.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublishSignUp {

  public PublishSignUp(ApplicationEventPublisher publisher) {}

  @Transactional
  public void execute(String command) {}
}
