package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.verifyemail.VerifyEmail;
import com.emm.mygame.backend.account.application.verifyemail.VerifyEmailCommand;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class VerifyEmailController {

  private final VerifyEmail verifyEmail;

  VerifyEmailController(VerifyEmail verifyEmail) {
    this.verifyEmail = verifyEmail;
  }

  @PostMapping("/auth/verify-email")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
    verifyEmail.execute(new VerifyEmailCommand(request.token()));
  }
}
