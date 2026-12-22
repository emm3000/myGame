package com.emm.mygame.backend.learning.words.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.words.domain.KeptCounts;
import com.emm.mygame.backend.learning.words.domain.LearnerWord;
import com.emm.mygame.backend.learning.words.domain.LearnerWords;
import com.emm.mygame.backend.learning.words.domain.SentenceSpan;
import com.emm.mygame.backend.learning.words.domain.WordToWorkOn;
import com.emm.mygame.backend.learning.words.domain.WordsToWorkOn;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class LearnerWordsResponseTest {

  private static final LearnerWord DINNER =
      new LearnerWord(
          "word-38",
          WordStanding.RECALL,
          "dinner",
          "cena",
          List.of(new SentenceSpan("Come home for ", false), new SentenceSpan("dinner", true)));

  @Test
  void never_prints_a_word_the_learner_studied() {
    var hardWord = new WordToWorkOn("word-53", 2, 6, Instant.parse("2026-12-20T09:00:00Z"));
    var learnerWords =
        new LearnerWords(
            List.of(DINNER),
            new WordsToWorkOn(List.of(hardWord), 0),
            List.of("word-60"),
            new KeptCounts(1, 0, 0));

    assertThat(LearnerWordsResponse.from(learnerWords).toString())
        .doesNotContain("word-", "dinner", "cena", "Come home");
  }
}
