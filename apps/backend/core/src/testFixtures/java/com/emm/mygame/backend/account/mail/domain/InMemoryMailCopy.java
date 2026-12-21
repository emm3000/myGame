package com.emm.mygame.backend.account.mail.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public class InMemoryMailCopy implements MailCopy {

  @Override
  public MailWording verificationMail(Scaffold scaffold, String link) {
    return new MailWording("verification " + scaffold, link);
  }

  @Override
  public MailWording resetMail(Scaffold scaffold, String link) {
    return new MailWording("reset " + scaffold, link);
  }
}
