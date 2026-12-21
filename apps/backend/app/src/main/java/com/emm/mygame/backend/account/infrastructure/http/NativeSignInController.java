package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhase;
import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhaseCommand;
import com.emm.mygame.backend.account.application.signin.SignIn;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NativeSignInController {

  private final SignIn signIn;
  private final ReadChromePhase readChromePhase;

  NativeSignInController(SignIn signIn, ReadChromePhase readChromePhase) {
    this.signIn = signIn;
    this.readChromePhase = readChromePhase;
  }

  @PostMapping("/auth/sign-in/native")
  NativeSessionResponse signIn(@Valid @RequestBody SignInRequest request) {
    SignedIn signedIn = signIn.execute(request.toCommand());
    Player player = signedIn.player();
    ChromePhase chromePhase =
        readChromePhase.execute(new ReadChromePhaseCommand(player.id(), player.scaffold()));
    return new NativeSessionResponse(
        signedIn.token().value(), PlayerResponse.of(player, chromePhase));
  }
}
