package com.emm.mygame.backend.account.application.requestpasswordreset;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.ResetLink;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RequestPasswordReset {

  private final PlayerRepository players;
  private final AccountTokenRepository accountTokens;
  private final TokenGenerator tokens;
  private final Clock clock;

  public RequestPasswordReset(
      PlayerRepository players,
      AccountTokenRepository accountTokens,
      TokenGenerator tokens,
      Clock clock) {
    this.players = players;
    this.accountTokens = accountTokens;
    this.tokens = tokens;
    this.clock = clock;
  }

  @Transactional
  public Optional<ResetLink> execute(RequestPasswordResetCommand command) {
    return players.findId(command.email()).flatMap(this::newLinkFor);
  }

  private Optional<ResetLink> newLinkFor(PlayerId playerId) {
    players.lock(playerId);
    Player player = players.find(playerId).orElseThrow();
    if (player.emailVerifiedAt().isEmpty()) {
      return Optional.empty();
    }

    Instant now = clock.instant();
    Token token = tokens.newToken();
    accountTokens.issue(
        AccountToken.issuedAt(now, TokenDigest.of(token.value()), playerId, AccountTokenKind.RESET),
        now);
    return Optional.of(new ResetLink(player.email(), player.scaffold(), token));
  }
}
