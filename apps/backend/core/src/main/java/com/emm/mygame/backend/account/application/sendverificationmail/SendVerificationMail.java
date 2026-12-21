package com.emm.mygame.backend.account.application.sendverificationmail;

import com.emm.mygame.backend.account.domain.WebUrl;
import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailCopy;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.MailWording;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import org.springframework.stereotype.Service;

@Service
public class SendVerificationMail {

  private final Mailer mailer;
  private final MailCopy mailCopy;
  private final WebUrl webUrl;

  public SendVerificationMail(Mailer mailer, MailCopy mailCopy, WebUrl webUrl) {
    this.mailer = mailer;
    this.mailCopy = mailCopy;
    this.webUrl = webUrl;
  }

  public MailDelivery execute(SendVerificationMailCommand command) {
    String link = webUrl.value() + "/verify-email?token=" + command.token().value();
    MailWording wording = mailCopy.verificationMail(command.scaffold(), link);
    return mailer.send(new Mail(command.email(), wording.subject(), wording.text()));
  }
}
