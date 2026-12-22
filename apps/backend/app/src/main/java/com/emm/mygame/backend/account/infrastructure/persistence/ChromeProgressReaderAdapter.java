package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.ChromeProgressReader;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeProgress;
import jakarta.persistence.Tuple;
import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
class ChromeProgressReaderAdapter implements ChromeProgressReader {

  private final ChromeProgressJpaRepository progress;

  ChromeProgressReaderAdapter(ChromeProgressJpaRepository progress) {
    this.progress = progress;
  }

  @Override
  public ChromeProgress findProgress(PlayerId playerId) {
    Tuple row = progress.findProgress(playerId.value());
    return new ChromeProgress(
        Set.of(row.get("held_word_ids", String[].class)),
        Set.of(row.get("retained_lesson_ids", String[].class)));
  }
}
