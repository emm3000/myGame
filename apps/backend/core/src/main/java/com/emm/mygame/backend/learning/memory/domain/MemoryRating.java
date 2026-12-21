package com.emm.mygame.backend.learning.memory.domain;

public enum MemoryRating {
  AGAIN(1),
  HARD(2),
  GOOD(3),
  EASY(4);

  private final int grade;

  MemoryRating(int grade) {
    this.grade = grade;
  }

  int grade() {
    return grade;
  }
}
