package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.feedback.domain.UnclearSentence;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.util.StringUtils;

record ServiceAnswer(
    String kind,
    String correction,
    String modelId,
    String promptId,
    String servedModel,
    int promptTokens,
    int cachedTokens,
    int completionTokens) {

  ServiceAnswer {
    boolean isNamed = Stream.of(modelId, promptId, servedModel).allMatch(StringUtils::hasLength);
    boolean isCounted =
        IntStream.of(promptTokens, cachedTokens, completionTokens).allMatch(count -> count >= 0);
    if (!isNamed || !isCounted) {
      throw new IllegalArgumentException("an answer names its models and counts its tokens");
    }
    boolean isCorrectionOfItsKind =
        switch (kind) {
          case "corrected" -> StringUtils.hasLength(correction);
          case "natural", "unclear" -> correction == null;
          case null, default -> false;
        };
    if (!isCorrectionOfItsKind) {
      throw new IllegalArgumentException("only a corrected sentence has a correction");
    }
  }

  FeedbackAnswer toDomain() {
    return new FeedbackAnswer(
        feedback(), modelId, promptId, servedModel, promptTokens, cachedTokens, completionTokens);
  }

  @Override
  public String toString() {
    return "ServiceAnswer[kind=" + kind + ", correction=redacted]";
  }

  private SentenceFeedback feedback() {
    return switch (kind) {
      case "corrected" -> new CorrectedSentence(correction);
      case "natural" -> new NaturalSentence();
      default -> new UnclearSentence();
    };
  }
}
