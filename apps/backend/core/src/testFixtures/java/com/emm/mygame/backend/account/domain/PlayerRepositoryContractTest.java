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
  private static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));
  private static final PlayerId CARLA = new PlayerId(new UUID(0, 3));
  private static final PasswordHash BRUNOS_PASSWORD = new PasswordHash("brunos-password-hash");
  private static final Instant DAWN = Instant.parse("2026-12-20T08:00:00Z");

  protected abstract PlayerRepository players();

  protected abstract void register(Player player);

  protected abstract PasswordHash findPasswordHash(PlayerId id);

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
    assertThat(players().find(BRUNO)).isEmpty();
  }

  @Test
  void refuses_to_save_a_player_that_never_registered() {
    var unregistered = new Player(BRUNO, "bruno@example.com", Scaffold.NONE, 0, null);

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

  @Test
  void stores_the_password_hash_of_one_player_alone() {
    players().add(bruno("bruno@example.com"), BRUNOS_PASSWORD, DAWN);

    players().storePasswordHash(ANA, new PasswordHash("anas-password-hash"));

    assertThat(findPasswordHash(ANA)).isEqualTo(new PasswordHash("anas-password-hash"));
    assertThat(findPasswordHash(BRUNO)).isEqualTo(BRUNOS_PASSWORD);
  }

  @Test
  void finds_a_new_player_with_every_field() {
    players().add(bruno("Bruno@Example.com"), BRUNOS_PASSWORD, DAWN);

    assertThat(players().find(BRUNO))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(bruno("Bruno@Example.com"));
  }

  @Test
  void a_new_player_starts_unverified_at_scaffold_version_0_whatever_they_are_added_with() {
    players()
        .add(new Player(BRUNO, "bruno@example.com", Scaffold.ES, 7, DAWN), BRUNOS_PASSWORD, DAWN);

    assertThat(players().find(BRUNO))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(bruno("bruno@example.com"));
  }

  @Test
  void an_email_with_a_dotless_i_is_not_the_one_with_an_i() {
    players().add(bruno("ines@example.com"), BRUNOS_PASSWORD, DAWN);
    var dotlessInes = new Player(CARLA, "\u0131nes@example.com", Scaffold.ES, 0, null);

    players().add(dotlessInes, BRUNOS_PASSWORD, DAWN);

    assertThat(players().find(CARLA)).isPresent();
  }

  @Test
  void refuses_a_new_player_whose_email_is_taken_in_another_letter_case() {
    Player bruno = bruno("aNA@example.com");

    assertThatThrownBy(() -> players().add(bruno, BRUNOS_PASSWORD, DAWN))
        .isInstanceOf(EmailTakenException.class);
  }

  @Test
  void a_new_player_with_a_stored_id_is_not_an_email_taken() {
    var sameId = new Player(ANA, "bruno@example.com", Scaffold.NONE, 0, null);

    assertThatThrownBy(() -> players().add(sameId, BRUNOS_PASSWORD, DAWN))
        .isNotInstanceOf(EmailTakenException.class);
  }

  @Test
  void answers_the_player_with_the_stored_scaffold_and_the_next_version() {
    Player changed = players().storeScaffold(ANA, Scaffold.ES).orElseThrow();

    assertThat(changed)
        .usingRecursiveComparison()
        .isEqualTo(new Player(ANA, "Ana@Example.com", Scaffold.ES, 4, null));
    assertThat(players().find(ANA)).get().usingRecursiveComparison().isEqualTo(changed);
  }

  @Test
  void storing_the_same_scaffold_again_still_adds_one_to_the_version() {
    assertThat(players().storeScaffold(ANA, Scaffold.NONE).orElseThrow().scaffoldVersion())
        .isEqualTo(4);
  }

  @Test
  void stores_no_scaffold_for_a_player_that_never_registered() {
    assertThat(players().storeScaffold(BRUNO, Scaffold.ES)).isEmpty();
  }

  @Test
  void finds_the_player_and_the_password_hash_of_an_email_in_any_letter_case() {
    players().add(bruno("Bruno@Example.com"), BRUNOS_PASSWORD, DAWN);

    assertThat(players().findCredentials("bRUNO@eXAMPLE.com"))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(new PlayerCredentials(bruno("Bruno@Example.com"), BRUNOS_PASSWORD));
  }

  @Test
  void finds_no_credentials_of_an_email_nobody_registered() {
    assertThat(players().findCredentials("bruno@example.com")).isEmpty();
  }

  @Test
  void finds_the_id_of_an_email_in_any_letter_case() {
    players().add(bruno("Bruno@Example.com"), BRUNOS_PASSWORD, DAWN);

    assertThat(players().findId("bRUNO@eXAMPLE.com")).contains(BRUNO);
  }

  @Test
  void finds_no_id_of_an_email_nobody_registered() {
    assertThat(players().findId("bruno@example.com")).isEmpty();
  }

  private static Player bruno(String email) {
    return new Player(BRUNO, email, Scaffold.ES, 0, null);
  }

  private static Player ana(int scaffoldVersion) {
    return new Player(ANA, "Ana@Example.com", Scaffold.NONE, scaffoldVersion, null);
  }
}
