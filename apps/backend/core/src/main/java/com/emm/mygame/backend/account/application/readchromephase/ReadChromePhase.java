package com.emm.mygame.backend.account.application.readchromephase;

import com.emm.mygame.backend.account.domain.ChromeProgressReader;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import org.springframework.stereotype.Service;

@Service
public class ReadChromePhase {

  private final ChromeProgressReader chromeProgress;
  private final ChromeLessons chromeLessons;

  public ReadChromePhase(ChromeProgressReader chromeProgress, ChromeLessons chromeLessons) {
    this.chromeProgress = chromeProgress;
    this.chromeLessons = chromeLessons;
  }

  public ChromePhase execute(ReadChromePhaseCommand command) {
    return chromeLessons.choosePhase(
        command.scaffold(), chromeProgress.findProgress(command.playerId()));
  }
}
