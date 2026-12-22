package com.emm.mygame.backend.learning.frames.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.frames.domain.KeepGoingWord;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.scaffold.domain.SupportLanguage;
import com.emm.mygame.backend.learning.scaffold.domain.SupportPlace;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import java.util.List;
import org.junit.jupiter.api.Test;

class KeepGoingFramesResponseTest {

  @Test
  void never_prints_a_frame_the_learner_reads() {
    var cena = new WordSupport(SupportPlace.BESIDE, "cena", SupportLanguage.ES);
    var dinner =
        new KeepGoingWord(
            "word-38",
            List.of(
                List.of(
                    new PlainSpan("Come home for "),
                    new SupportedSpan("dinner", "word-38", cena))));

    assertThat(KeepGoingFramesResponse.from(List.of(dinner)).toString())
        .doesNotContain("word-", "dinner", "cena", "Come home");
  }
}
