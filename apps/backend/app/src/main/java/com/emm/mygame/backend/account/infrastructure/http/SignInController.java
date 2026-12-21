package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.checkpassword.CheckPassword;
import com.emm.mygame.backend.account.application.checkpassword.CheckedCredentials;
import com.emm.mygame.backend.account.application.signin.SignIn;
import com.emm.mygame.backend.account.application.signin.SignInCommand;
import com.emm.mygame.backend.account.domain.SignedIn;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SignInController {

  private final CheckPassword checkPassword;
  private final SignIn signIn;
  private final SignedInAnswers signedInAnswers;

  SignInController(CheckPassword checkPassword, SignIn signIn, SignedInAnswers signedInAnswers) {
    this.checkPassword = checkPassword;
    this.signIn = signIn;
    this.signedInAnswers = signedInAnswers;
  }

  @PostMapping("/auth/sign-in")
  ResponseEntity<PlayerResponse> signIn(@Valid @RequestBody SignInRequest request) {
    CheckedCredentials checked = checkPassword.execute(request.toCommand());
    SignedIn signedIn = signIn.execute(new SignInCommand(checked));
    return signedInAnswers.withCookie(HttpStatus.OK, signedIn);
  }
}
