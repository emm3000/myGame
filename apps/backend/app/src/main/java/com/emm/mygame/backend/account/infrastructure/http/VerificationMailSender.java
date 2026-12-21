package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.Mail;
import com.emm.mygame.backend.account.domain.MailCopy;
import com.emm.mygame.backend.account.domain.MailDelivery;
import com.emm.mygame.backend.account.domain.MailWording;
import com.emm.mygame.backend.account.domain.Mailer;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

class VerificationMailSender {

  private final Mailer mailer;
  private final MailCopy mailCopy;
  private final String webUrl;

  VerificationMailSender(Mailer mailer, MailCopy mailCopy, String webUrl) {
    this.mailer = mailer;
    this.mailCopy = mailCopy;
    this.webUrl = webUrl;
  }

  MailDelivery send(String email, Scaffold scaffold, Token token) {
    String link = webUrl + "/verify-email?token=" + token.value();
    MailWording wording = mailCopy.verificationMail(scaffold, link);
    return mailer.send(new Mail(email, wording.subject(), wording.text()));
  }
}
