package com.emm.mygame.backend.platform.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ChoiceIdsTest {

  @Test
  void gives_each_of_three_equal_hashes_its_own_id_as_hono_does() {
    var hash = new TextHash(0xb02ef395);

    assertThat(ChoiceIds.of(List.of(hash, hash, hash)))
        .containsExactly("b02ef395", "3b1ef474", "0067ee37");
  }
}
