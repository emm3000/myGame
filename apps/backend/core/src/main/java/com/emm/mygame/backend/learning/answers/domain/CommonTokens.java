package com.emm.mygame.backend.learning.answers.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

record CommonTokens(Set<Integer> frameIndexes, Set<Integer> typedIndexes) {

  CommonTokens {
    frameIndexes = Set.copyOf(frameIndexes);
    typedIndexes = Set.copyOf(typedIndexes);
  }

  static CommonTokens of(List<String> frame, List<String> typed) {
    int[][] commonLengths = commonLengthsOf(frame, typed);
    Set<Integer> frameIndexes = new HashSet<>();
    Set<Integer> typedIndexes = new HashSet<>();
    int frameCount = frame.size();
    int typedCount = typed.size();
    while (frameCount > 0 && typedCount > 0) {
      if (frame.get(frameCount - 1).equals(typed.get(typedCount - 1))) {
        frameCount--;
        typedCount--;
        frameIndexes.add(frameCount);
        typedIndexes.add(typedCount);
      } else if (commonLengths[frameCount - 1][typedCount]
          > commonLengths[frameCount][typedCount - 1]) {
        frameCount--;
      } else {
        typedCount--;
      }
    }
    return new CommonTokens(frameIndexes, typedIndexes);
  }

  private static int[][] commonLengthsOf(List<String> frame, List<String> typed) {
    int[][] lengths = new int[frame.size() + 1][typed.size() + 1];
    for (int frameCount = 1; frameCount <= frame.size(); frameCount++) {
      for (int typedCount = 1; typedCount <= typed.size(); typedCount++) {
        lengths[frameCount][typedCount] =
            frame.get(frameCount - 1).equals(typed.get(typedCount - 1))
                ? lengths[frameCount - 1][typedCount - 1] + 1
                : Math.max(
                    lengths[frameCount - 1][typedCount], lengths[frameCount][typedCount - 1]);
      }
    }
    return lengths;
  }
}
