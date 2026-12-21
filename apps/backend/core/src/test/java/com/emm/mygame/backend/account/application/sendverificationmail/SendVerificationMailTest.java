package com.emm.mygame.backend.account.application.sendverificationmail;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.VerificationLink;
import com.emm.mygame.backend.account.domain.WebUrl;
import com.emm.mygame.backend.account.mail.domain.InMemoryMailer;
import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.MailWording;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.Test;

class SendVerificationMailTest {

  private static final SendVerificationMailCommand TO_ANA =
      new SendVerificationMailCommand(
          new VerificationLink("ana@example.com", Scaffold.ES, new Token("link-token")));

  @Test
  void mails_the_link_in_the_players_language() {
    InMemoryMailer mailer = InMemoryMailer.reachable();

    assertThat(sendWith(mailer)).isEqualTo(MailDelivery.SENT);
    assertThat(mailer.deliveredTo("ana@example.com"))
        .containsExactly(
            new Mail(
                "ana@example.com", "ES", "https://townword.example/verify-email?token=link-token"));
  }

  @Test
  void answers_failed_when_the_mail_is_not_sent() {
    assertThat(sendWith(InMemoryMailer.unreachable())).isEqualTo(MailDelivery.FAILED);
  }

  @Test
  void a_command_prints_neither_the_address_nor_the_token() {
    assertThat(TO_ANA.toString()).doesNotContain("ana@example.com", "link-token");
  }

  private static MailDelivery sendWith(InMemoryMailer mailer) {
    var sendVerificationMail =
        new SendVerificationMail(
            mailer,
            (scaffold, link) -> new MailWording(scaffold.name(), link),
            new WebUrl("https://townword.example"));
    return sendVerificationMail.execute(TO_ANA);
  }
}
