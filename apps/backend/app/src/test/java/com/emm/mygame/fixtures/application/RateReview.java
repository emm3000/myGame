package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;

@Service
public class RateReview {

  public void execute(String command) {}

  @Service
  public static class RateLesson {

    public RateLesson(RateReview rateReview) {}

    public void execute(String command) {}
  }
}
