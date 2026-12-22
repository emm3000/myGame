package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.scaffold.domain.ChromeProgress;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class ChromeProgressReaderContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  protected abstract ChromeProgressReader chromeProgress();

  protected abstract void holdCard(PlayerId playerId, String wordId);

  protected abstract void retainLesson(PlayerId playerId, String lessonId);

  @Test
  void answers_every_word_and_every_lesson_of_the_player() {
    holdCard(ANA, "word-1");
    holdCard(ANA, "word-2");
    retainLesson(ANA, "lesson-1");
    retainLesson(ANA, "lesson-2");

    assertThat(chromeProgress().findProgress(ANA))
        .isEqualTo(new ChromeProgress(Set.of("word-1", "word-2"), Set.of("lesson-1", "lesson-2")));
  }

  @Test
  void answers_an_empty_progress_for_a_player_who_holds_nothing() {
    assertThat(chromeProgress().findProgress(ANA))
        .isEqualTo(new ChromeProgress(Set.of(), Set.of()));
  }

  @Test
  void leaves_out_the_cards_and_lessons_of_another_player() {
    holdCard(ANA, "word-1");
    retainLesson(ANA, "lesson-1");
    holdCard(BRUNO, "word-2");
    retainLesson(BRUNO, "lesson-2");

    assertThat(chromeProgress().findProgress(ANA))
        .isEqualTo(new ChromeProgress(Set.of("word-1"), Set.of("lesson-1")));
  }
}
