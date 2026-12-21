package com.emm.mygame.backend.account.application.readchromephase;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.InMemoryChromeProgressReader;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReadChromePhaseTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));

  private final InMemoryChromeProgressReader chromeProgress = new InMemoryChromeProgressReader();
  private final ReadChromePhase readChromePhase =
      new ReadChromePhase(
          chromeProgress,
          new ChromeLessons(List.of(new ChromeLesson("lesson-1", List.of("word-1")))));

  @Test
  void the_phase_follows_what_the_player_holds() {
    chromeProgress.holdCard(ANA, "word-1");

    assertThat(readChromePhase.execute(new ReadChromePhaseCommand(ANA, Scaffold.ES)))
        .isEqualTo(ChromePhase.BOTH);
  }

  @Test
  void the_phase_follows_the_scaffold_of_the_player() {
    assertThat(readChromePhase.execute(new ReadChromePhaseCommand(ANA, Scaffold.NONE)))
        .isEqualTo(ChromePhase.ENGLISH);
  }
}
