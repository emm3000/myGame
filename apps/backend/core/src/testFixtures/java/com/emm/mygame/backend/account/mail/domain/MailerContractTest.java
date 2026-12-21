package com.emm.mygame.backend.account.mail.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

public abstract class MailerContractTest {

  protected static final Mail TO_ANA =
      new Mail("ana@example.com", "Confirma tu correo", "Abre:\n\nhttps://townword.example/ñ?a=b");

  protected abstract Mailer mailer();

  protected abstract Mailer unreachableMailer();

  protected abstract List<Mail> deliveredTo(String recipient);

  @Test
  void delivers_a_mail_as_it_was_given() {
    MailDelivery delivery = mailer().send(TO_ANA);

    assertThat(delivery).isEqualTo(MailDelivery.SENT);
    assertThat(deliveredTo(TO_ANA.to())).containsExactly(TO_ANA);
  }

  @Test
  void delivers_nothing_to_another_recipient() {
    mailer().send(TO_ANA);

    assertThat(deliveredTo("berta@example.com")).isEmpty();
  }

  @Test
  void answers_failed_when_the_server_cannot_be_reached() {
    assertThat(unreachableMailer().send(TO_ANA)).isEqualTo(MailDelivery.FAILED);
  }
}
