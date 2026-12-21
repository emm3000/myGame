package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.requestpasswordreset.RequestPasswordReset;
import com.emm.mygame.backend.account.application.requestpasswordreset.RequestPasswordResetCommand;
import com.emm.mygame.backend.account.application.sendresetmail.SendResetMail;
import com.emm.mygame.backend.account.application.sendresetmail.SendResetMailCommand;
import com.emm.mygame.backend.account.domain.ResetLink;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.platform.infrastructure.concurrent.AfterResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RequestPasswordResetController {

  private static final Logger LOG = LoggerFactory.getLogger(RequestPasswordResetController.class);
  private static final String WORK_NAME = "reset request";

  private final RequestPasswordReset requestPasswordReset;
  private final SendResetMail sendResetMail;
  private final AfterResponse afterResponse;

  RequestPasswordResetController(
      RequestPasswordReset requestPasswordReset,
      SendResetMail sendResetMail,
      AfterResponse afterResponse) {
    this.requestPasswordReset = requestPasswordReset;
    this.sendResetMail = sendResetMail;
    this.afterResponse = afterResponse;
  }

  @PostMapping("/auth/forgot-password")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestPasswordReset(@Valid @RequestBody RequestPasswordResetRequest request) {
    RequestPasswordResetCommand command = request.toCommand();
    afterResponse.defer(WORK_NAME, () -> mailALinkFor(command));
  }

  private void mailALinkFor(RequestPasswordResetCommand command) {
    requestPasswordReset.execute(command).ifPresent(this::mail);
  }

  private void mail(ResetLink link) {
    MailDelivery delivery = sendResetMail.execute(new SendResetMailCommand(link));
    if (delivery == MailDelivery.FAILED) {
      LOG.warn("{} MailNotSent", WORK_NAME);
    }
  }
}
