package com.emm.mygame.backend.learning.words.infrastructure.http;

import com.emm.mygame.backend.learning.words.domain.LearnerWords;
import java.util.List;

record LearnerWordsResponse(
    List<LearnerWordResponse> words,
    List<WordToWorkOnResponse> toWorkOn,
    int toWorkOnKeptCount,
    List<String> learnedLast,
    KeptCountsResponse keptCounts) {

  LearnerWordsResponse {
    words = List.copyOf(words);
    toWorkOn = List.copyOf(toWorkOn);
    learnedLast = List.copyOf(learnedLast);
  }

  static LearnerWordsResponse from(LearnerWords learnerWords) {
    return new LearnerWordsResponse(
        learnerWords.words().stream().map(LearnerWordResponse::from).toList(),
        learnerWords.toWorkOn().shown().stream().map(WordToWorkOnResponse::from).toList(),
        learnerWords.toWorkOn().keptCount(),
        learnerWords.learnedLastWordIds(),
        KeptCountsResponse.from(learnerWords.keptCounts()));
  }

  @Override
  public String toString() {
    return ("LearnerWordsResponse[words=redacted, toWorkOn=redacted, "
            + "toWorkOnKeptCount=%d, learnedLast=redacted, keptCounts=%s]")
        .formatted(toWorkOnKeptCount, keptCounts);
  }
}
