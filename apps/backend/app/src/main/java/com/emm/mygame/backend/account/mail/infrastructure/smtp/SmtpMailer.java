package com.emm.mygame.backend.account.mail.infrastructure.smtp;

import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpMailer implements Mailer {

  private static final Logger LOG = LoggerFactory.getLogger(SmtpMailer.class);

  private final JavaMailSender sender;
  private final String from;

  SmtpMailer(JavaMailSender sender, String from) {
    this.sender = sender;
    this.from = from;
  }

  @Override
  public MailDelivery send(Mail mail) {
    try {
      sender.send(messageOf(mail));
      return MailDelivery.SENT;
    } catch (MailException failure) {
      LOG.warn("a mail was not sent: {}", causeOf(failure).getClass().getSimpleName());
      return MailDelivery.FAILED;
    }
  }

  private SimpleMailMessage messageOf(Mail mail) {
    var message = new SimpleMailMessage();
    message.setFrom(from);
    message.setTo(mail.to());
    message.setSubject(mail.subject());
    message.setText(mail.text());
    return message;
  }

  private static Throwable causeOf(MailException failure) {
    Exception reason =
        failure instanceof MailSendException refused
            ? Stream.of(refused.getMessageExceptions()).findFirst().orElse(refused)
            : failure;
    return NestedExceptionUtils.getMostSpecificCause(reason);
  }
}
