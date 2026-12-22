package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.retention.domain.WordRetention;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public record KeptCounts(int recall, int hold, int retained) {

  static KeptCounts count(Set<String> keptWordIds, WordRetention retention) {
    List<WordStanding> standings = keptWordIds.stream().map(retention::findStanding).toList();
    return new KeptCounts(
        Collections.frequency(standings, WordStanding.RECALL),
        Collections.frequency(standings, WordStanding.HOLD),
        Collections.frequency(standings, WordStanding.RETAINED));
  }
}
