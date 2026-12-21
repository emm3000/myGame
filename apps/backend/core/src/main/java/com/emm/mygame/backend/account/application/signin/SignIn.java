package com.emm.mygame.backend.account.application.signin;

import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerCredentials;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class SignIn {

  private final PlayerRepository players;
  private final PasswordHasher passwords;
  private final TokenGenerator tokens;
  private final SessionRepository sessions;
  private final Clock clock;

  public SignIn(
      PlayerRepository players,
      PasswordHasher passwords,
      TokenGenerator tokens,
      SessionRepository sessions,
      Clock clock) {
    this.players = players;
    this.passwords = passwords;
    this.tokens = tokens;
    this.sessions = sessions;
    this.clock = clock;
  }

  public SignedIn execute(SignInCommand command) {
    Optional<PlayerCredentials> credentials = players.findCredentials(command.email());
    boolean isMatch =
        credentials
            .map(stored -> passwords.matches(stored.passwordHash(), command.password()))
            .orElseGet(() -> passwords.matchesDecoy(command.password()));
    if (!isMatch) {
      throw new InvalidCredentialsException();
    }
    return openSessionFor(credentials.orElseThrow().player());
  }

  private SignedIn openSessionFor(Player player) {
    Token token = tokens.newToken();
    Instant expiresAt = clock.instant().plus(Session.LIFETIME);
    sessions.open(new Session(TokenDigest.of(token.value()), player.id(), expiresAt));
    return new SignedIn(player, token, expiresAt);
  }
}
