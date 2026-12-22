package com.emm.mygame.backend.learning.reviews.application.requestreviewhint;

public record WordHint(String firstLetter, int letterCount) {

  static WordHint of(String word) {
    int[] letters = word.codePoints().toArray();
    return new WordHint(Character.toString(letters[0]), letters.length);
  }
}
