package com.emm.mygame.backend.learning.answers.domain;

import java.util.List;

public record SentenceComparison(List<FrameWordSpan> frame, List<TypedWordSpan> typed) {

  public SentenceComparison {
    frame = List.copyOf(frame);
    typed = List.copyOf(typed);
  }

  public static SentenceComparison of(String frame, String typed) {
    WrittenSentence writtenFrame = WrittenSentence.of(frame);
    WrittenSentence writtenTyped = WrittenSentence.of(typed);
    CommonTokens common = CommonTokens.of(writtenFrame.tokens(), writtenTyped.tokens());
    return new SentenceComparison(
        writtenFrame.spans().stream()
            .map(span -> new FrameWordSpan(span.text(), !span.isWithin(common.frameIndexes())))
            .toList(),
        writtenTyped.spans().stream()
            .map(span -> new TypedWordSpan(span.text(), !span.isWithin(common.typedIndexes())))
            .toList());
  }

  public boolean isSameSentence() {
    return frame.stream().noneMatch(FrameWordSpan::isMissed)
        && typed.stream().noneMatch(TypedWordSpan::isExtra);
  }
}
