package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.signin.SignIn;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NativeSignInController {

  private final SignIn signIn;
  private final SignedInAnswers signedInAnswers;

  NativeSignInController(SignIn signIn, SignedInAnswers signedInAnswers) {
    this.signIn = signIn;
    this.signedInAnswers = signedInAnswers;
  }

  @PostMapping("/auth/sign-in/native")
  NativeSessionResponse signIn(@Valid @RequestBody SignInRequest request) {
    return signedInAnswers.withToken(signIn.execute(request.toCommand()));
  }
}
