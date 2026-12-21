package com.emm.mygame.backend.account.infrastructure.smtp;

import com.emm.mygame.backend.account.domain.Mail;
import com.emm.mygame.backend.account.domain.MailDelivery;
import com.emm.mygame.backend.account.domain.Mailer;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailParseException;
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
    } catch (MailSendException refused) {
      Exception reason = Stream.of(refused.getMessageExceptions()).findFirst().orElse(refused);
      return failedBy(reason);
    } catch (MailAuthenticationException unauthenticated) {
      return failedBy(unauthenticated);
    } catch (MailParseException unwritable) {
      throw new IllegalArgumentException("a mail's recipient is not an email address");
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

  private static MailDelivery failedBy(Exception reason) {
    Throwable cause = NestedExceptionUtils.getMostSpecificCause(reason);
    LOG.warn("a mail was not sent: {}", cause.getClass().getSimpleName());
    return MailDelivery.FAILED;
  }
}
