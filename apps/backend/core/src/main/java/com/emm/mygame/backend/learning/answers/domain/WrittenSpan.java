package com.emm.mygame.backend.learning.answers.domain;

import java.util.Set;
import java.util.stream.IntStream;

record WrittenSpan(String text, int firstTokenIndex, int tokenCount) {

  boolean isWithin(Set<Integer> commonIndexes) {
    return IntStream.range(firstTokenIndex, firstTokenIndex + tokenCount)
        .allMatch(commonIndexes::contains);
  }
}
