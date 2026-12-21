package com.emm.mygame.backend.account.application.verifyemail;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerifyEmail {

  private final AccountTokenRepository accountTokens;
  private final PlayerRepository players;
  private final Clock clock;

  public VerifyEmail(AccountTokenRepository accountTokens, PlayerRepository players, Clock clock) {
    this.accountTokens = accountTokens;
    this.players = players;
    this.clock = clock;
  }

  @Transactional
  public void execute(VerifyEmailCommand command) {
    Instant now = clock.instant();
    TokenDigest digest = TokenDigest.of(command.token());
    PlayerId playerId = accountTokens.findPlayerId(digest).orElseThrow(TokenInvalidException::new);
    players.lock(playerId);

    AccountToken token = accountTokens.find(digest).orElseThrow(TokenInvalidException::new);
    token.redeem(AccountTokenKind.VERIFY, now);
    accountTokens.save(token);

    Player player = players.find(playerId).orElseThrow();
    player.verifyEmail(now);
    players.save(player);
  }
}
