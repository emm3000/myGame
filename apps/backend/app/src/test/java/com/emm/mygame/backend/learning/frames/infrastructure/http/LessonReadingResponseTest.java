package com.emm.mygame.backend.learning.frames.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LessonReadingResponseTest {

  @Test
  void never_prints_a_word_a_meaning_a_frame_or_its_lesson() {
    var cena = new WordSupportResponse("beside", "cena", "es");
    var dinner =
        new ReadableWordResponse(
            "word-38",
            "dinner",
            cena,
            List.of(new FrameSpanResponse("Come home for ", null, false)));

    assertThat(new LessonReadingResponse("lesson-3", List.of(dinner), 4))
        .asString()
        .doesNotContain("word-", "dinner", "cena", "Come home", "lesson-3")
        .contains("keptCount=4");
  }
}
