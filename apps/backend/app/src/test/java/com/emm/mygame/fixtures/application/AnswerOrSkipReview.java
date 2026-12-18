package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;

@Service
public class AnswerOrSkipReview {

  public String execute(String command) {
    return command;
  }

  public String skip(String command) {
    return command;
  }
}
