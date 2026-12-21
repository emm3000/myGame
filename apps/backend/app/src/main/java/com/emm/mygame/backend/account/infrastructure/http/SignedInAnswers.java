package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhase;
import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhaseCommand;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
class SignedInAnswers {

  private final ReadChromePhase readChromePhase;
  private final SessionCookie sessionCookie;

  SignedInAnswers(ReadChromePhase readChromePhase, SessionCookie sessionCookie) {
    this.readChromePhase = readChromePhase;
    this.sessionCookie = sessionCookie;
  }

  ResponseEntity<PlayerResponse> withCookie(HttpStatus status, SignedIn signedIn) {
    return ResponseEntity.status(status)
        .header(
            HttpHeaders.SET_COOKIE,
            sessionCookie.carrying(signedIn.token().value(), signedIn.expiresAt()))
        .body(playerIn(signedIn));
  }

  NativeSessionResponse withToken(SignedIn signedIn) {
    return new NativeSessionResponse(signedIn.token().value(), playerIn(signedIn));
  }

  private PlayerResponse playerIn(SignedIn signedIn) {
    Player player = signedIn.player();
    ChromePhase chromePhase =
        readChromePhase.execute(new ReadChromePhaseCommand(player.id(), player.scaffold()));
    return PlayerResponse.of(player, chromePhase);
  }
}
