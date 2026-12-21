package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhase;
import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhaseCommand;
import com.emm.mygame.backend.account.application.signin.SignIn;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SignInController {

  private final SignIn signIn;
  private final ReadChromePhase readChromePhase;
  private final SessionCookie sessionCookie;

  SignInController(SignIn signIn, ReadChromePhase readChromePhase, SessionCookie sessionCookie) {
    this.signIn = signIn;
    this.readChromePhase = readChromePhase;
    this.sessionCookie = sessionCookie;
  }

  @PostMapping("/auth/sign-in")
  ResponseEntity<PlayerResponse> signIn(@Valid @RequestBody SignInRequest request) {
    SignedIn signedIn = signIn.execute(request.toCommand());
    Player player = signedIn.player();
    ChromePhase chromePhase =
        readChromePhase.execute(new ReadChromePhaseCommand(player.id(), player.scaffold()));
    return ResponseEntity.ok()
        .header(
            HttpHeaders.SET_COOKIE,
            sessionCookie.carrying(signedIn.token().value(), signedIn.expiresAt()))
        .body(PlayerResponse.of(player, chromePhase));
  }
}
