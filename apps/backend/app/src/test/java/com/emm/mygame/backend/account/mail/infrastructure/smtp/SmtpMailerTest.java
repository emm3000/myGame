package com.emm.mygame.backend.account.mail.infrastructure.smtp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.emm.mygame.backend.Mailpit;
import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import com.emm.mygame.backend.account.mail.domain.MailerContractTest;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SmtpMailerTest extends MailerContractTest {

  private static final String FROM = "myGame <no-reply@mygame.local>";

  @BeforeEach
  void emptyTheInbox() {
    Mailpit.empty();
  }

  @Override
  protected Mailer mailer() {
    return mailerTo(Mailpit.smtpUrl());
  }

  @Override
  protected Mailer unreachableMailer() {
    return mailerTo("smtp://127.0.0.1:1");
  }

  @Override
  protected List<Mail> deliveredTo(String recipient) {
    return Mailpit.messages().stream()
        .filter(message -> message.to().getFirst().address().equals(recipient))
        .map(message -> new Mail(recipient, message.subject(), textOf(message)))
        .toList();
  }

  @ParameterizedTest
  @ValueSource(strings = {"smtp", "smtps"})
  void answers_failed_within_five_seconds_when_the_server_never_speaks(String protocol)
      throws IOException {
    try (var silentServer = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      Mailer mailer = mailerTo(protocol + "://127.0.0.1:" + silentServer.getLocalPort());

      MailDelivery delivery =
          assertTimeoutPreemptively(Duration.ofSeconds(5), () -> mailer.send(TO_ANA));

      assertThat(delivery).isEqualTo(MailDelivery.FAILED);
    }
  }

  @Test
  void logs_a_failure_by_its_class_alone(CapturedOutput output) {
    unreachableMailer().send(TO_ANA);

    assertThat(output)
        .contains("a mail was not sent: ConnectException")
        .doesNotContain(TO_ANA.to())
        .doesNotContain("townword.example");
  }

  @ParameterizedTest
  @EnumSource
  void answers_sent_when_the_server_accepts_the_mail_and_never_answers_quit(
      ScriptedSmtpServer.AnswerToQuit answerToQuit) throws IOException {
    try (var server = new ScriptedSmtpServer(answerToQuit)) {
      Mailer mailer = mailerTo(server.smtpUrl());

      MailDelivery delivery =
          assertTimeoutPreemptively(Duration.ofSeconds(5), () -> mailer.send(TO_ANA));

      assertThat(delivery).isEqualTo(MailDelivery.SENT);
    }
  }

  private static Mailer mailerTo(String smtpUrl) {
    return new SmtpMailer(SmtpConfiguration.senderTo(smtpUrl), FROM);
  }

  private static String textOf(Mailpit.Message message) {
    return message.text().replace("\r\n", "\n").stripTrailing();
  }
}
