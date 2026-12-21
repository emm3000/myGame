package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.InMemoryMailer;
import com.emm.mygame.backend.account.domain.Mail;
import com.emm.mygame.backend.account.domain.MailCopy;
import com.emm.mygame.backend.account.domain.MailWording;
import com.emm.mygame.backend.account.domain.Mailer;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class VerificationMailConfigurationTest {

  private final InMemoryMailer mailer = InMemoryMailer.reachable();
  private final ApplicationContextRunner application =
      new ApplicationContextRunner()
          .withBean(Mailer.class, () -> mailer)
          .withBean(MailCopy.class, () -> (_, link) -> new MailWording("Confirm", link))
          .withPropertyValues("SMTP_PASSWORD=secret")
          .withUserConfiguration(VerificationMailConfiguration.class);

  @ParameterizedTest
  @CsvSource({
    "http://localhost:3259, http://localhost:3259/verify-email?token=abc",
    "https://townword.example/, https://townword.example/verify-email?token=abc",
    "https://townword.example/app/, https://townword.example/app/verify-email?token=abc"
  })
  void a_link_drops_the_slash_at_the_end_of_the_webs_url(String webUrl, String link) {
    application
        .withPropertyValues("WEB_URL=" + webUrl)
        .run(context -> {
          context
              .getBean(VerificationMailSender.class)
              .send("ana@example.com", Scaffold.ES, new Token("abc"));

          assertThat(mailer.deliveredTo("ana@example.com"))
              .containsExactly(new Mail("ana@example.com", "Confirm", link));
        });
  }

  @Test
  void does_not_start_without_the_webs_url() {
    assertStartNamesTheVariable(application);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "secret",
        "http:",
        "http://",
        "ftp://secret.example",
        "https://secret.example:port",
        "https://secret example",
        "${SMTP_PASSWORD}",
        "https://${SMTP_PASSWORD}:port",
        "https://${nowhere}secret"
      })
  void does_not_start_on_a_malformed_url_and_never_prints_it(String webUrl) {
    assertStartNamesTheVariable(application.withPropertyValues("WEB_URL=" + webUrl));
  }

  private static void assertStartNamesTheVariable(ApplicationContextRunner application) {
    application.run(context ->
        assertThat(context)
            .getFailure()
            .hasStackTraceContaining("WEB_URL must be")
            .extracting(Throwables::getStackTrace)
            .asString()
            .doesNotContain("secret"));
  }
}
