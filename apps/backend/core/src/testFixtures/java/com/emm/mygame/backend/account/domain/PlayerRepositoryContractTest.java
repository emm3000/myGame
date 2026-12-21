package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class PlayerRepositoryContractTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final PlayerId UNREGISTERED = new PlayerId(new UUID(0, 2));
  private static final Instant DAWN = Instant.parse("2026-12-20T08:00:00Z");

  protected abstract PlayerRepository players();

  protected abstract void register(PlayerId id, Scaffold scaffold);

  @BeforeEach
  void register_ana() {
    register(ANA, Scaffold.NONE);
  }

  @Test
  void finds_a_registered_player_with_every_field() {
    assertThat(players().find(ANA))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(new Player(ANA, Scaffold.NONE, null));
  }

  @Test
  void finds_no_player_that_never_registered() {
    assertThat(players().find(UNREGISTERED)).isEmpty();
  }

  @Test
  void refuses_to_save_a_player_that_never_registered() {
    var unregistered = new Player(UNREGISTERED, Scaffold.NONE, null);

    assertThatThrownBy(() -> players().save(unregistered)).isInstanceOf(RuntimeException.class);
  }

  @Test
  void keeps_the_instant_an_email_was_verified() {
    Player ana = players().find(ANA).orElseThrow();
    ana.verifyEmail(DAWN);

    players().save(ana);

    assertThat(players().find(ANA).orElseThrow().emailVerifiedAt()).contains(DAWN);
  }
}
