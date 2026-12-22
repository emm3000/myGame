package com.emm.mygame.backend.learning.frames.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextReadingResponseTest {

  @Test
  void never_prints_a_title_a_sentence_or_a_words_support() {
    var dinner = new TextSpanResponse("dinner", new WordSupportResponse("beside", "cena", "es"));
    var response =
        new TextReadingResponse(
            "text-2",
            "After Hours",
            List.of(List.of(new TextSpanResponse("We had ", null), dinner)));

    assertThat(response).asString().doesNotContain("After Hours", "We had", "dinner", "cena");
  }
}
