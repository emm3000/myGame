package com.emm.mygame.backend.account.mail.domain;

import java.util.ArrayList;
import java.util.List;

public class InMemoryMailer implements Mailer {

  private final MailDelivery delivery;
  private final List<Mail> delivered = new ArrayList<>();

  private InMemoryMailer(MailDelivery delivery) {
    this.delivery = delivery;
  }

  public static InMemoryMailer reachable() {
    return new InMemoryMailer(MailDelivery.SENT);
  }

  public static InMemoryMailer unreachable() {
    return new InMemoryMailer(MailDelivery.FAILED);
  }

  @Override
  public MailDelivery send(Mail mail) {
    if (delivery == MailDelivery.SENT) {
      delivered.add(mail);
    }
    return delivery;
  }

  public List<Mail> deliveredTo(String recipient) {
    return delivered.stream().filter(mail -> mail.to().equals(recipient)).toList();
  }
}
