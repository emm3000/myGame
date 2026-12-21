package com.emm.mygame.backend.account.domain;

class InMemoryChromeProgressReaderTest extends ChromeProgressReaderContractTest {

  private final InMemoryChromeProgressReader chromeProgress = new InMemoryChromeProgressReader();

  @Override
  protected ChromeProgressReader chromeProgress() {
    return chromeProgress;
  }

  @Override
  protected void holdCard(PlayerId playerId, String wordId) {
    chromeProgress.holdCard(playerId, wordId);
  }

  @Override
  protected void retainLesson(PlayerId playerId, String lessonId) {
    chromeProgress.retainLesson(playerId, lessonId);
  }
}
