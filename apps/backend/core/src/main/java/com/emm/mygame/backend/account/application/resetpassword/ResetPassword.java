package com.emm.mygame.backend.account.application.resetpassword;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResetPassword {

  private final PasswordHasher passwords;
  private final AccountTokenRepository accountTokens;
  private final PlayerRepository players;
  private final SessionRepository sessions;
  private final Clock clock;

  public ResetPassword(
      PasswordHasher passwords,
      AccountTokenRepository accountTokens,
      PlayerRepository players,
      SessionRepository sessions,
      Clock clock) {
    this.passwords = passwords;
    this.accountTokens = accountTokens;
    this.players = players;
    this.sessions = sessions;
    this.clock = clock;
  }

  @Transactional
  public void execute(ResetPasswordCommand command) {
    PasswordHash newHash = passwords.hashOf(command.password().value());
    Instant now = clock.instant();
    TokenDigest digest = TokenDigest.of(command.token());
    PlayerId playerId = accountTokens.findPlayerId(digest).orElseThrow(TokenInvalidException::new);
    players.lock(playerId);

    AccountToken token = accountTokens.find(digest).orElseThrow(TokenInvalidException::new);
    token.redeem(AccountTokenKind.RESET, now);
    accountTokens.save(token);
    players.storePasswordHash(playerId, newHash);
    sessions.closeSessionsOf(playerId);
  }
}
