package com.emm.mygame.backend.account.mail.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.Mailpit;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailCopy;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.MailWording;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class VerificationMailTest extends SharedPostgres {

  private static final String LINK = "https://townword.example/verify-email?token=abc";

  private final MailCopy copy;
  private final Mailer mailer;

  VerificationMailTest(MailCopy copy, Mailer mailer) {
    this.copy = copy;
    this.mailer = mailer;
  }

  @DynamicPropertySource
  static void nameTheMailServer(DynamicPropertyRegistry registry) {
    registry.add("SMTP_URL", Mailpit::smtpUrl);
  }

  @ParameterizedTest
  @CsvSource({"ES, Confirma tu correo", "NONE, Confirm your email"})
  void the_received_mail_is_the_catalogs_in_the_players_language(
      Scaffold scaffold, String subject) {
    Mailpit.empty();
    MailWording wording = copy.verificationMail(scaffold, LINK);

    MailDelivery delivery =
        mailer.send(new Mail("ana@example.com", wording.subject(), wording.text()));

    assertThat(delivery).isEqualTo(MailDelivery.SENT);
    Mailpit.Message received = Mailpit.messages().getFirst();
    assertThat(received.from()).isEqualTo(new Mailpit.Address("myGame", "no-reply@mygame.local"));
    assertThat(received.to())
        .extracting(Mailpit.Address::address)
        .isEqualTo(List.of("ana@example.com"));
    assertThat(received.subject()).isEqualTo(subject);
    assertThat(received.text().replace("\r\n", "\n").stripTrailing())
        .isEqualTo(wording.text())
        .contains(LINK);
  }
}
