package com.emm.mygame.backend.learning.reviews.domain;

import java.util.Optional;

public class LoggedAnswer {

  private final String text;
  private final String nearMissAnswer;
  private final boolean isHintShown;
  private final String shownFrame;
  private final SentenceGrade sentenceGrade;

  public LoggedAnswer(
      String text,
      String nearMissAnswer,
      boolean isHintShown,
      String shownFrame,
      SentenceGrade sentenceGrade) {
    this.text = text;
    this.nearMissAnswer = nearMissAnswer;
    this.isHintShown = isHintShown;
    this.shownFrame = shownFrame;
    this.sentenceGrade = sentenceGrade;
  }

  public String text() {
    return text;
  }

  public Optional<String> nearMissAnswer() {
    return Optional.ofNullable(nearMissAnswer);
  }

  public boolean isHintShown() {
    return isHintShown;
  }

  public Optional<String> shownFrame() {
    return Optional.ofNullable(shownFrame);
  }

  public Optional<SentenceGrade> sentenceGrade() {
    return Optional.ofNullable(sentenceGrade);
  }
}
