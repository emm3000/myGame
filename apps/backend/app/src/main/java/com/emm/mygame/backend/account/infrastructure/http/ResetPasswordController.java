package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.resetpassword.ResetPassword;
import com.emm.mygame.backend.account.application.resetpassword.ResetPasswordCommand;
import com.emm.mygame.backend.account.domain.NewPassword;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ResetPasswordController {

  private final ResetPassword resetPassword;

  ResetPasswordController(ResetPassword resetPassword) {
    this.resetPassword = resetPassword;
  }

  @PostMapping("/auth/reset-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
    resetPassword.execute(
        new ResetPasswordCommand(request.token(), NewPassword.of(request.password())));
  }
}
