package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.MailCopy;
import com.emm.mygame.backend.account.domain.Mailer;
import java.net.URI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
class VerificationMailConfiguration {

  @Bean
  VerificationMailSender verificationMailSender(
      Mailer mailer, MailCopy mailCopy, Environment environment) {
    return new VerificationMailSender(mailer, mailCopy, webUrlIn(environment));
  }

  private static String webUrlIn(Environment environment) {
    try {
      return withoutLastSlash(environment.getProperty("WEB_URL", ""));
    } catch (IllegalArgumentException malformed) {
      throw new IllegalStateException("WEB_URL must be an http:// or https:// URL with a host");
    }
  }

  private static String withoutLastSlash(String webUrl) {
    URI url = URI.create(webUrl);
    boolean isWeb = "http".equals(url.getScheme()) || "https".equals(url.getScheme());
    if (!isWeb || url.getHost() == null) {
      throw new IllegalArgumentException("not the URL of a web client");
    }
    return webUrl.endsWith("/") ? webUrl.substring(0, webUrl.length() - 1) : webUrl;
  }
}
