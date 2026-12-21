package com.emm.mygame.backend.account.domain;

public interface Mailer {

  MailDelivery send(Mail mail);
}
