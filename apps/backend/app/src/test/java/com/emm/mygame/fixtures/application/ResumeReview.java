package com.emm.mygame.fixtures.application;

import org.springframework.stereotype.Service;

@Service
public class ResumeReview {

  public void execute(String command) {}

  public record Resumption(ResumeReview resumeReview) {}
}
