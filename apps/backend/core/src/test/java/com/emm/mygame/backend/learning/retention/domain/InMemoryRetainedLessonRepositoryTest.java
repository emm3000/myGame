package com.emm.mygame.backend.learning.retention.domain;

class InMemoryRetainedLessonRepositoryTest extends RetainedLessonRepositoryContractTest {

  private final RetainedLessonRepository retainedLessons = new InMemoryRetainedLessonRepository();

  @Override
  protected RetainedLessonRepository retainedLessons() {
    return retainedLessons;
  }
}
