package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.signup.SignUp;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NativeSignUpController {

  private final SignUp signUp;
  private final SignedInAnswers signedInAnswers;

  NativeSignUpController(SignUp signUp, SignedInAnswers signedInAnswers) {
    this.signUp = signUp;
    this.signedInAnswers = signedInAnswers;
  }

  @PostMapping("/auth/sign-up/native")
  @ResponseStatus(HttpStatus.CREATED)
  NativeSessionResponse signUp(@Valid @RequestBody SignUpRequest request) {
    return signedInAnswers.withToken(signUp.execute(request.toCommand()));
  }
}
