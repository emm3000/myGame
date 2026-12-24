package com.emm.mygame.backend.placement.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class AskingPlacementResponseTest {

  @Test
  void never_prints_a_word_or_a_meaning() {
    var dinner =
        new PlacementItemResponse(
            "word-38", "dinner", List.of(new PlacementChoiceResponse("5f6c1476", "cena")));

    assertThat(new AskingPlacementResponse("asking", 2, List.of(dinner), List.of()))
        .asString()
        .doesNotContain("word-", "dinner", "cena", "5f6c1476")
        .contains("band=2");
  }
}
