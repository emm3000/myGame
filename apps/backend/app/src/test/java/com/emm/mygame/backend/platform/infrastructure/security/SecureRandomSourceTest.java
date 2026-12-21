package com.emm.mygame.backend.platform.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.platform.domain.RandomSource;
import com.emm.mygame.backend.platform.domain.RandomSourceContractTest;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SecureRandomSourceTest extends RandomSourceContractTest {

  private final RandomSource random = new SecureRandomSource();

  @Override
  protected RandomSource random() {
    return random;
  }

  @Test
  void every_item_can_be_drawn() {
    Stream<String> drawn =
        Stream.generate(() -> random.sampleOf(HEADWORDS, 1))
            .limit(400)
            .flatMap(sample -> sample.stream());

    assertThat(drawn.distinct()).containsExactlyInAnyOrderElementsOf(HEADWORDS);
  }
}
