package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

record CurriculumFile(
    int chromeLessonCount,
    List<String> lessonIds,
    KeepGoing keepGoing,
    int keptSecondsBeforeDue,
    WordsToWorkOn wordsToWorkOn,
    FeedbackBudget feedbackBudget) {

  record KeepGoing(int wordsPerRead, int secondsBeforeDue) {

    KeepGoing {
      requirePositive("keepGoing.wordsPerRead", wordsPerRead);
      requirePositive("keepGoing.secondsBeforeDue", secondsBeforeDue);
    }
  }

  record WordsToWorkOn(int misses, int lastReviews, int wordsPerRead) {

    WordsToWorkOn {
      requirePositive("wordsToWorkOn.misses", misses);
      requirePositive("wordsToWorkOn.lastReviews", lastReviews);
      requirePositive("wordsToWorkOn.wordsPerRead", wordsPerRead);
    }
  }

  record FeedbackBudget(int requestsPerPlayer, int requestsPerGame) {

    FeedbackBudget {
      requirePositive("feedbackBudget.requestsPerPlayer", requestsPerPlayer);
      requirePositive("feedbackBudget.requestsPerGame", requestsPerGame);
    }
  }

  CurriculumFile {
    if (chromeLessonCount < 0) {
      throw new IllegalArgumentException("chromeLessonCount is " + chromeLessonCount);
    }
    if (keepGoing == null || wordsToWorkOn == null || feedbackBudget == null) {
      throw new IllegalArgumentException(
          "a curriculum needs keepGoing, wordsToWorkOn and feedbackBudget");
    }
    requirePositive("keptSecondsBeforeDue", keptSecondsBeforeDue);
    if (lessonIds == null || lessonIds.isEmpty()) {
      throw new IllegalArgumentException("a curriculum names no lesson");
    }
    lessonIds = List.copyOf(lessonIds);
  }

  private static void requirePositive(String term, int value) {
    if (value <= 0) {
      throw new IllegalArgumentException(term + " is " + value);
    }
  }
}
