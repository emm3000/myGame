package com.emm.mygame.backend.account.application.resetpassword;

import com.emm.mygame.backend.account.domain.NewPassword;

public record ResetPasswordCommand(String token, NewPassword password) {

  @Override
  public String toString() {
    return "ResetPasswordCommand[token=redacted, password=redacted]";
  }
}
