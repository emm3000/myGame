package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.sendverificationmail.SendVerificationMail;
import com.emm.mygame.backend.account.application.sendverificationmail.SendVerificationMailCommand;
import com.emm.mygame.backend.account.application.signup.SignUp;
import com.emm.mygame.backend.account.application.signup.SignedUp;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NativeSignUpController {

  private final SignUp signUp;
  private final SendVerificationMail sendVerificationMail;
  private final SignedInAnswers signedInAnswers;

  NativeSignUpController(
      SignUp signUp, SendVerificationMail sendVerificationMail, SignedInAnswers signedInAnswers) {
    this.signUp = signUp;
    this.sendVerificationMail = sendVerificationMail;
    this.signedInAnswers = signedInAnswers;
  }

  @PostMapping("/auth/sign-up/native")
  @ResponseStatus(HttpStatus.CREATED)
  NativeSessionResponse signUp(@Valid @RequestBody SignUpRequest request) {
    SignedUp signedUp = signUp.execute(request.toCommand());
    sendVerificationMail.execute(new SendVerificationMailCommand(signedUp.link()));
    return signedInAnswers.withToken(signedUp.signedIn());
  }
}
