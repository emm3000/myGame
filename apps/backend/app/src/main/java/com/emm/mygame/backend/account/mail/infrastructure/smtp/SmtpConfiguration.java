package com.emm.mygame.backend.account.mail.infrastructure.smtp;

import com.emm.mygame.backend.account.mail.domain.Mailer;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.util.StringUtils;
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
  Mailer mailer(Environment environment) {
    return new SmtpMailer(senderFrom(environment), fromAddress(environment));
  }

  private static JavaMailSenderImpl senderFrom(Environment environment) {
    try {
      return senderTo(environment.getProperty("SMTP_URL", ""));
    } catch (IllegalArgumentException malformed) {
      throw new IllegalStateException(
          "SMTP_URL must be an smtp:// or smtps:// URL with a host and no ?options;"
              + " in its user and password a literal % is %25 and a literal $ is %24");
    }
  }

  private static String fromAddress(Environment environment) {
    try {
      String from = environment.getProperty("MAIL_FROM", "");
      new InternetAddress(from, true);
      return from;
    } catch (AddressException | IllegalArgumentException malformed) {
      throw new IllegalStateException("MAIL_FROM must be one address, such as Name <a@b.example>");
    }
  }

  static JavaMailSenderImpl senderTo(String smtpUrl) {
    UriComponents url =
        UriComponentsBuilder.fromUriString(smtpUrl, UriComponentsBuilder.ParserType.WHAT_WG)
            .build();
    boolean isTls = "smtps".equals(url.getScheme());
    boolean isSmtp = isTls || "smtp".equals(url.getScheme());
    if (!isSmtp || !StringUtils.hasLength(url.getHost()) || url.getQuery() != null) {
      throw new IllegalArgumentException("not the URL of an SMTP server");
    }

    int defaultPort = isTls ? TLS_PORT : SUBMISSION_PORT;
    var sender = new JavaMailSenderImpl();
    sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
    sender.setHost(url.getHost());
    sender.setPort(url.getPort() > 0 ? url.getPort() : defaultPort);
    if (StringUtils.hasLength(url.getUserInfo())) {
      signIn(sender, url.getUserInfo());
    }
    sender.setJavaMailProperties(settingsOf(isTls));
    return sender;
  }

  private static Properties settingsOf(boolean isTls) {
    var settings = new Properties();
    settings.setProperty("mail.smtp.connectiontimeout", CONNECT_TIMEOUT_MILLISECONDS);
    settings.setProperty("mail.smtp.timeout", SOCKET_TIMEOUT_MILLISECONDS);
    settings.setProperty("mail.smtp.writetimeout", SOCKET_TIMEOUT_MILLISECONDS);
    settings.setProperty("mail.smtp.quitwait", "false");
    settings.setProperty("mail.smtp.ssl.enable", String.valueOf(isTls));
    settings.setProperty("mail.smtp.starttls.enable", "true");
    return settings;
  }

  private static void signIn(JavaMailSenderImpl sender, String userInfo) {
    String[] credentials = userInfo.split(":", 2);
    String password = credentials.length == 2 ? credentials[1] : "";
    sender.setUsername(UriUtils.decode(credentials[0], StandardCharsets.UTF_8));
    sender.setPassword(UriUtils.decode(password, StandardCharsets.UTF_8));
  }
}
