package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;

@Service
public class SkipLesson {

  public void execute(String command) {}

  public record Answers(AnswerReview answerReview) {}
}
