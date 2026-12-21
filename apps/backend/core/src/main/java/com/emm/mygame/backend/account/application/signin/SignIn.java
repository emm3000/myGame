package com.emm.mygame.backend.account.application.signin;

import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SignIn {

  private final PlayerRepository players;
  private final TokenGenerator tokens;
  private final SessionRepository sessions;
  private final Clock clock;

  public SignIn(
      PlayerRepository players, TokenGenerator tokens, SessionRepository sessions, Clock clock) {
    this.players = players;
    this.tokens = tokens;
    this.sessions = sessions;
    this.clock = clock;
  }

  @Transactional
  public SignedIn execute(SignInCommand command) {
    PlayerCredentials checked = command.checked().credentials();
    players.lock(checked.player().id());

    Player player =
        players
            .findCredentials(checked.player().email())
            .filter(stored -> stored.passwordHash().equals(checked.passwordHash()))
            .map(PlayerCredentials::player)
            .orElseThrow(InvalidCredentialsException::new);
    return openSessionFor(player);
  }

  private SignedIn openSessionFor(Player player) {
    Token token = tokens.newToken();
    Instant expiresAt = clock.instant().plus(Session.LIFETIME);
    sessions.open(new Session(TokenDigest.of(token.value()), player.id(), expiresAt));
    return new SignedIn(player, token, expiresAt);
  }
}
