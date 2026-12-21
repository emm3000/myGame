package com.emm.mygame.backend.account.mail.domain;

import java.util.List;

class InMemoryMailerTest extends MailerContractTest {

  private final InMemoryMailer mailer = InMemoryMailer.reachable();

  @Override
  protected Mailer mailer() {
    return mailer;
  }

  @Override
  protected Mailer unreachableMailer() {
    return InMemoryMailer.unreachable();
  }

  @Override
  protected List<Mail> deliveredTo(String recipient) {
    return mailer.deliveredTo(recipient);
  }
}
