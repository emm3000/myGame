package com.emm.mygame.backend.account.application.resendverificationmail;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import com.emm.mygame.backend.account.domain.VerificationLink;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResendVerificationMail {

  private final PlayerRepository players;
  private final AccountTokenRepository accountTokens;
  private final TokenGenerator tokens;
  private final Clock clock;

  public ResendVerificationMail(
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
  public Optional<VerificationLink> execute(ResendVerificationMailCommand command) {
    players.lock(command.playerId());
    Player player = players.find(command.playerId()).orElseThrow();
    if (player.emailVerifiedAt().isPresent()) {
      return Optional.empty();
    }

    Instant now = clock.instant();
    Token token = tokens.newToken();
    accountTokens.issue(
        AccountToken.issuedAt(
            now, TokenDigest.of(token.value()), player.id(), AccountTokenKind.VERIFY),
        now);
    return Optional.of(new VerificationLink(player.email(), player.scaffold(), token));
  }
}
