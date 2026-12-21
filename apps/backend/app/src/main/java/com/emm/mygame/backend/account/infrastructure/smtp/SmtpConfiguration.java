package com.emm.mygame.backend.account.infrastructure.smtp;

import com.emm.mygame.backend.account.domain.Mailer;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.util.StringUtils;
import org.springframework.web.util.InvalidUrlException;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

@Configuration
class SmtpConfiguration {

  private static final String CONNECT_TIMEOUT_MILLISECONDS = "3000";
  private static final String SOCKET_TIMEOUT_MILLISECONDS = "3000";
  private static final int SUBMISSION_PORT = 587;
  private static final int TLS_PORT = 465;

  @Bean
  Mailer mailer(@Value("${SMTP_URL}") String smtpUrl, @Value("${MAIL_FROM}") String from) {
    requireOneAddress(from);
    return new SmtpMailer(senderTo(smtpUrl), from);
  }

  static JavaMailSenderImpl senderTo(String smtpUrl) {
    UriComponents url = serverOf(smtpUrl);
    boolean isTls = "smtps".equals(url.getScheme());
    int defaultPort = isTls ? TLS_PORT : SUBMISSION_PORT;
    var sender = new JavaMailSenderImpl();
    sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
    sender.setHost(url.getHost());
    sender.setPort(url.getPort() > 0 ? url.getPort() : defaultPort);
    if (StringUtils.hasLength(url.getUserInfo())) {
      signIn(sender, url.getUserInfo());
    }

    Properties settings = sender.getJavaMailProperties();
    settings.setProperty("mail.smtp.connectiontimeout", CONNECT_TIMEOUT_MILLISECONDS);
    settings.setProperty("mail.smtp.timeout", SOCKET_TIMEOUT_MILLISECONDS);
    settings.setProperty("mail.smtp.writetimeout", SOCKET_TIMEOUT_MILLISECONDS);
    settings.setProperty("mail.smtp.ssl.enable", String.valueOf(isTls));
    settings.setProperty("mail.smtp.starttls.enable", "true");
    return sender;
  }

  private static void signIn(JavaMailSenderImpl sender, String userInfo) {
    String[] credentials = userInfo.split(":", 2);
    String password = credentials.length == 2 ? credentials[1] : "";
    sender.setUsername(UriUtils.decode(credentials[0], StandardCharsets.UTF_8));
    sender.setPassword(UriUtils.decode(password, StandardCharsets.UTF_8));
  }

  private static UriComponents serverOf(String smtpUrl) {
    try {
      UriComponents url =
          UriComponentsBuilder.fromUriString(smtpUrl, UriComponentsBuilder.ParserType.WHAT_WG)
              .build();
      boolean isSmtp = "smtp".equals(url.getScheme()) || "smtps".equals(url.getScheme());
      if (isSmtp && StringUtils.hasLength(url.getHost()) && url.getQuery() == null) {
        return url;
      }
    } catch (InvalidUrlException malformed) {
      throw malformedServer();
    }
    throw malformedServer();
  }

  private static IllegalStateException malformedServer() {
    return new IllegalStateException(
        "SMTP_URL must be an smtp:// or smtps:// URL with a host and no ?options");
  }

  private static void requireOneAddress(String from) {
    try {
      new InternetAddress(from, true);
    } catch (AddressException malformed) {
      throw new IllegalStateException("MAIL_FROM must be one address, such as Name <a@b.example>");
    }
  }
}
