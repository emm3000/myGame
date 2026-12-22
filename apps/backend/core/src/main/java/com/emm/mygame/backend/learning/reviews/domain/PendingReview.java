package com.emm.mygame.backend.learning.reviews.domain;

import java.util.Optional;

public class PendingReview {

  private final boolean isHintShown;
  private final String shownFrame;
  private final String nearMissAnswer;
  private final String typedSentence;

  public PendingReview(
      boolean isHintShown, String shownFrame, String nearMissAnswer, String typedSentence) {
    this.isHintShown = isHintShown;
    this.shownFrame = shownFrame;
    this.nearMissAnswer = nearMissAnswer;
    this.typedSentence = typedSentence;
  }

  public static PendingReview fresh() {
    return new PendingReview(false, null, null, null);
  }

  public PendingReview withNearMiss(String answer) {
    return new PendingReview(isHintShown, shownFrame, answer, typedSentence);
  }

  public PendingReview withShownFrame(String frame) {
    return new PendingReview(isHintShown, frame, nearMissAnswer, typedSentence);
  }

  public PendingReview withTypedSentence(String sentence) {
    return new PendingReview(isHintShown, shownFrame, nearMissAnswer, sentence);
  }

  public boolean isHintShown() {
    return isHintShown;
  }

  public Optional<String> shownFrame() {
    return Optional.ofNullable(shownFrame);
  }

  public Optional<String> nearMissAnswer() {
    return Optional.ofNullable(nearMissAnswer);
  }

  public Optional<String> typedSentence() {
    return Optional.ofNullable(typedSentence);
  }
}
