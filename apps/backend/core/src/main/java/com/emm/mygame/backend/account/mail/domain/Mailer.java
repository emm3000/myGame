package com.emm.mygame.backend.account.mail.domain;

public interface Mailer {

  MailDelivery send(Mail mail);
}
