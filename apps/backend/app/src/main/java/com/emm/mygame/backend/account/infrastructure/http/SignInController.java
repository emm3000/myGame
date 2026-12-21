package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.signin.SignIn;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SignInController {

  private final SignIn signIn;
  private final SignedInAnswers signedInAnswers;

  SignInController(SignIn signIn, SignedInAnswers signedInAnswers) {
    this.signIn = signIn;
    this.signedInAnswers = signedInAnswers;
  }

  @PostMapping("/auth/sign-in")
  ResponseEntity<PlayerResponse> signIn(@Valid @RequestBody SignInRequest request) {
    return signedInAnswers.withCookie(HttpStatus.OK, signIn.execute(request.toCommand()));
  }
}
