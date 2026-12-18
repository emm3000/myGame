package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnswerReview {

  @Transactional
  public String execute(String command) {
    return command;
  }
}
