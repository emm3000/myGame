package com.emm.mygame.backend.account.application.checkpassword;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerCredentials;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CheckPasswordTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final String ANAS_EMAIL = "ana@example.com";
  private static final String ANAS_PASSWORD = "piedra-y-oro";
  private static final String WRONG_PASSWORD = "lana-y-hierro";

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final CountingPasswordHasher passwords = new CountingPasswordHasher();
  private final CheckPassword checkPassword = new CheckPassword(players, passwords);

  private static class CountingPasswordHasher extends InMemoryPasswordHasher {

    private int checks;

    @Override
    public boolean matches(PasswordHash stored, String password) {
      checks++;
      return super.matches(stored, password);
    }

    @Override
    public boolean matchesDecoy(String password) {
      checks++;
      return super.matchesDecoy(password);
    }
  }

  @BeforeEach
  void register_ana() {
    var ana = new Player(ANA, ANAS_EMAIL, Scaffold.ES, 0, null);
    players.add(ana, passwords.hashOf(ANAS_PASSWORD), Instant.parse("2026-12-20T08:00:00Z"));
  }

  @Test
  void answers_the_player_whose_email_and_password_match() {
    assertThat(check(ANAS_EMAIL, ANAS_PASSWORD).player().id()).isEqualTo(ANA);
  }

  @Test
  void answers_the_hash_the_password_was_checked_against() {
    assertThat(check(ANAS_EMAIL, ANAS_PASSWORD).passwordHash())
        .isEqualTo(players.passwordHashOf(ANA));
  }

  @Test
  void refuses_a_wrong_password_after_one_check() {
    assertThatThrownBy(() -> check(ANAS_EMAIL, WRONG_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);

    assertThat(passwords.checks).isEqualTo(1);
  }

  @Test
  void refuses_an_unknown_email_after_one_check() {
    assertThatThrownBy(() -> check("nobody@example.com", WRONG_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);

    assertThat(passwords.checks).isEqualTo(1);
  }

  private PlayerCredentials check(String email, String password) {
    return checkPassword.execute(new CheckPasswordCommand(email, password)).credentials();
  }
}
