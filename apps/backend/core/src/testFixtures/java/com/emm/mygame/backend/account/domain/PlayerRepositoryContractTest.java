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

  protected abstract void register(Player player);

  @BeforeEach
  void register_ana() {
    register(ana(3));
  }

  @Test
  void finds_a_registered_player_with_every_field() {
    assertThat(players().find(ANA)).get().usingRecursiveComparison().isEqualTo(ana(3));
  }

  @Test
  void finds_no_player_that_never_registered() {
    assertThat(players().find(UNREGISTERED)).isEmpty();
  }

  @Test
  void refuses_to_save_a_player_that_never_registered() {
    var unregistered = new Player(UNREGISTERED, "bruno@example.com", Scaffold.NONE, 0, null);

    assertThatThrownBy(() -> players().save(unregistered)).isInstanceOf(RuntimeException.class);
  }

  @Test
  void keeps_the_stored_scaffold_version_when_a_player_is_saved() {
    players().save(ana(2));

    assertThat(players().find(ANA).orElseThrow().scaffoldVersion()).isEqualTo(3);
  }

  @Test
  void keeps_the_instant_an_email_was_verified() {
    Player ana = players().find(ANA).orElseThrow();
    ana.verifyEmail(DAWN);

    players().save(ana);

    assertThat(players().find(ANA).orElseThrow().emailVerifiedAt()).contains(DAWN);
  }

  private static Player ana(int scaffoldVersion) {
    return new Player(ANA, "Ana@Example.com", Scaffold.NONE, scaffoldVersion, null);
  }
}
