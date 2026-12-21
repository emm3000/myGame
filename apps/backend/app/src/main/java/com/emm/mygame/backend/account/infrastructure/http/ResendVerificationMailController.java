package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.resendverificationmail.ResendVerificationMail;
import com.emm.mygame.backend.account.application.resendverificationmail.ResendVerificationMailCommand;
import com.emm.mygame.backend.account.application.resendverificationmail.VerificationLink;
import com.emm.mygame.backend.account.application.sendverificationmail.SendVerificationMail;
import com.emm.mygame.backend.account.application.sendverificationmail.SendVerificationMailCommand;
import com.emm.mygame.backend.account.domain.MailNotSentException;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ResendVerificationMailController {

  private final ResendVerificationMail resendVerificationMail;
  private final SendVerificationMail sendVerificationMail;

  ResendVerificationMailController(
      ResendVerificationMail resendVerificationMail, SendVerificationMail sendVerificationMail) {
    this.resendVerificationMail = resendVerificationMail;
    this.sendVerificationMail = sendVerificationMail;
  }

  @PostMapping("/auth/verify-email/resend")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void resend(@AuthenticationPrincipal Session session) {
    Optional<VerificationLink> issued =
        resendVerificationMail.execute(new ResendVerificationMailCommand(session.playerId()));
    issued.ifPresent(this::mail);
  }

  private void mail(VerificationLink link) {
    MailDelivery delivery =
        sendVerificationMail.execute(
            new SendVerificationMailCommand(link.email(), link.scaffold(), link.token()));
    if (delivery == MailDelivery.FAILED) {
      throw new MailNotSentException();
    }
  }
}
