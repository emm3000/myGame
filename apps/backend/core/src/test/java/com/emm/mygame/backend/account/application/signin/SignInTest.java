package com.emm.mygame.backend.account.application.signin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.InMemorySessionRepository;
import com.emm.mygame.backend.account.domain.InMemoryTokenGenerator;
import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SignInTest {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant IN_THIRTY_DAYS = NOW.plus(Duration.ofDays(30));
  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final String ANAS_EMAIL = "ana@example.com";
  private static final String ANAS_PASSWORD = "piedra-y-oro";
  private static final String WRONG_PASSWORD = "lana-y-hierro";
  private static final TokenDigest NEW_SESSION = TokenDigest.of("new-session");

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final CountingPasswordHasher passwords = new CountingPasswordHasher();
  private final InMemorySessionRepository sessions = new InMemorySessionRepository();
  private final SignIn signIn =
      new SignIn(
          players,
          passwords,
          new InMemoryTokenGenerator("new-session"),
          sessions,
          Clock.fixed(NOW, ZoneOffset.UTC));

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
    players.add(ana, passwords.hashOf(ANAS_PASSWORD), NOW);
  }

  @Test
  void answers_the_player_whose_email_and_password_match() {
    assertThat(signInAs(ANAS_EMAIL, ANAS_PASSWORD).player().id()).isEqualTo(ANA);
  }

  @Test
  void opens_a_session_of_thirty_days_for_the_token_it_answers() {
    SignedIn signedIn = signInAs(ANAS_EMAIL, ANAS_PASSWORD);

    assertThat(signedIn.token().value()).isEqualTo("new-session");
    assertThat(signedIn.expiresAt()).isEqualTo(IN_THIRTY_DAYS);
    assertThat(sessions.renew(NEW_SESSION, IN_THIRTY_DAYS.minusMillis(1), IN_THIRTY_DAYS))
        .contains(ANA);
  }

  @Test
  void refuses_a_wrong_password() {
    assertThatThrownBy(() -> signInAs(ANAS_EMAIL, WRONG_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);
  }

  @Test
  void refuses_an_unknown_email() {
    assertThatThrownBy(() -> signInAs("nobody@example.com", ANAS_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);
  }

  @Test
  void a_known_email_pays_one_password_check() {
    assertThatThrownBy(() -> signInAs(ANAS_EMAIL, WRONG_PASSWORD));

    assertThat(passwords.checks).isEqualTo(1);
  }

  @Test
  void an_unknown_email_pays_one_password_check() {
    assertThatThrownBy(() -> signInAs("nobody@example.com", WRONG_PASSWORD));

    assertThat(passwords.checks).isEqualTo(1);
  }

  private SignedIn signInAs(String email, String password) {
    return signIn.execute(new SignInCommand(email, password));
  }
}
