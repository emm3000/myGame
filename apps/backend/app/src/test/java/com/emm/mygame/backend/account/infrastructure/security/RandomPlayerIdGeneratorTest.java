package com.emm.mygame.backend.account.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerIdGenerator;
import org.junit.jupiter.api.Test;

class RandomPlayerIdGeneratorTest {

  private final PlayerIdGenerator ids = new RandomPlayerIdGenerator();

  @Test
  void two_ids_are_never_equal() {
    assertThat(ids.newId()).isNotEqualTo(ids.newId());
  }
}
