package com.emm.mygame.backend.account.application.signup;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.DomainEventPublisher;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerIdGenerator;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerSignedUp;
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
public class SignUp {

  private final PasswordHasher passwords;
  private final PlayerIdGenerator ids;
  private final PlayerRepository players;
  private final TokenGenerator tokens;
  private final SessionRepository sessions;
  private final AccountTokenRepository accountTokens;
  private final DomainEventPublisher events;
  private final Clock clock;

  public SignUp(
      PasswordHasher passwords,
      PlayerIdGenerator ids,
      PlayerRepository players,
      TokenGenerator tokens,
      SessionRepository sessions,
      AccountTokenRepository accountTokens,
      DomainEventPublisher events,
      Clock clock) {
    this.passwords = passwords;
    this.ids = ids;
    this.players = players;
    this.tokens = tokens;
    this.sessions = sessions;
    this.accountTokens = accountTokens;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public SignedIn execute(SignUpCommand command) {
    PasswordHash hash = passwords.hashOf(command.password().value());
    Instant now = clock.instant();
    var player = new Player(ids.newId(), command.email().value(), command.scaffold(), 0, null);
    players.add(player, hash, now);
    SignedIn signedIn = openSessionFor(player, now);
    Token verifyToken = issueVerifyTokenFor(player, now);
    events.publish(new PlayerSignedUp(player.email(), player.scaffold(), verifyToken));
    return signedIn;
  }

  private SignedIn openSessionFor(Player player, Instant now) {
    Token token = tokens.newToken();
    Instant expiresAt = now.plus(Session.LIFETIME);
    sessions.open(new Session(TokenDigest.of(token.value()), player.id(), expiresAt));
    return new SignedIn(player, token, expiresAt);
  }

  private Token issueVerifyTokenFor(Player player, Instant now) {
    Token token = tokens.newToken();
    accountTokens.issue(
        AccountToken.issuedAt(
            now, TokenDigest.of(token.value()), player.id(), AccountTokenKind.VERIFY),
        now);
    return token;
  }
}
