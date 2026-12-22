package com.emm.mygame.backend.learning.overview.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class StoredLearnerTest {

  @Test
  void holds_each_word_it_has_a_card_of() {
    var entered = new EnteredCard(Instant.parse("2026-12-20T08:00:00Z"));
    var learner =
        new StoredLearner(
            List.of(new HeldCard("word-1", entered), new HeldCard("word-2", entered)),
            List.of(),
            List.of(),
            List.of(),
            Scaffold.ES,
            0);

    assertThat(learner.heldWordIds()).containsExactlyInAnyOrder("word-1", "word-2");
  }
}
