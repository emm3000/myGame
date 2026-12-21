package com.emm.mygame.backend.account.application.signin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.application.checkpassword.CheckPassword;
import com.emm.mygame.backend.account.application.checkpassword.CheckPasswordCommand;
import com.emm.mygame.backend.account.application.checkpassword.CheckedCredentials;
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
  private static final TokenDigest NEW_SESSION = TokenDigest.of("new-session");

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryPasswordHasher passwords = new InMemoryPasswordHasher();
  private final InMemorySessionRepository sessions = new InMemorySessionRepository();
  private final SignIn signIn =
      new SignIn(
          players,
          new InMemoryTokenGenerator("new-session"),
          sessions,
          Clock.fixed(NOW, ZoneOffset.UTC));

  @BeforeEach
  void register_ana() {
    var ana = new Player(ANA, "ana@example.com", Scaffold.ES, 0, null);
    players.add(ana, passwords.hashOf("piedra-y-oro"), NOW);
  }

  @Test
  void opens_a_session_of_thirty_days_for_the_token_it_answers() {
    SignedIn signedIn = signIn.execute(new SignInCommand(anasCredentials()));

    assertThat(signedIn.token().value()).isEqualTo("new-session");
    assertThat(signedIn.expiresAt()).isEqualTo(IN_THIRTY_DAYS);
    assertThat(sessions.renew(NEW_SESSION, IN_THIRTY_DAYS.minusMillis(1), IN_THIRTY_DAYS))
        .contains(ANA);
  }

  @Test
  void refuses_a_password_reset_since_it_was_checked() {
    CheckedCredentials checked = anasCredentials();
    players.storePasswordHash(ANA, new PasswordHash("reset-hash"));

    assertThatThrownBy(() -> signIn.execute(new SignInCommand(checked)))
        .isInstanceOf(InvalidCredentialsException.class);
    assertThat(sessions.renew(NEW_SESSION, NOW, IN_THIRTY_DAYS)).isEmpty();
  }

  @Test
  void answers_the_player_as_stored_once_the_password_is_checked() {
    CheckedCredentials checked = anasCredentials();
    players.storeScaffold(ANA, Scaffold.NONE);

    assertThat(signIn.execute(new SignInCommand(checked)).player())
        .usingRecursiveComparison()
        .isEqualTo(new Player(ANA, "ana@example.com", Scaffold.NONE, 1, null));
  }

  private CheckedCredentials anasCredentials() {
    return new CheckPassword(players, passwords)
        .execute(new CheckPasswordCommand("ana@example.com", "piedra-y-oro"));
  }
}
