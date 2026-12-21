package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.signup.SignUp;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SignUpController {

  private final SignUp signUp;
  private final SignedInAnswers signedInAnswers;

  SignUpController(SignUp signUp, SignedInAnswers signedInAnswers) {
    this.signUp = signUp;
    this.signedInAnswers = signedInAnswers;
  }

  @PostMapping("/auth/sign-up")
  ResponseEntity<PlayerResponse> signUp(@Valid @RequestBody SignUpRequest request) {
    return signedInAnswers.withCookie(HttpStatus.CREATED, signUp.execute(request.toCommand()));
  }
}
