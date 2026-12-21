package com.emm.mygame.backend.account.mail.infrastructure.smtp;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.mail.domain.Mailer;
import java.util.Properties;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class SmtpConfigurationTest {

  private static final String SMTP_URL = "SMTP_URL=smtp://127.0.0.1:1025";
  private static final String MAIL_FROM = "MAIL_FROM=myGame <no-reply@mygame.local>";

  private final ApplicationContextRunner application =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(PropertyPlaceholderAutoConfiguration.class))
          .withUserConfiguration(SmtpConfiguration.class);

  @Test
  void starts_with_both_variables() {
    application
        .withPropertyValues(SMTP_URL, MAIL_FROM)
        .run(context -> assertThat(context).hasSingleBean(Mailer.class));
  }

  @Test
  void does_not_start_without_the_server() {
    assertStartNames("SMTP_URL", MAIL_FROM);
  }

  @Test
  void does_not_start_without_the_sender() {
    assertStartNames("MAIL_FROM", SMTP_URL);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "secret",
        "smtp:",
        "smtp://",
        "http://ana:secret@mail.example",
        "smtp://ana:secret@mail.example:port",
        "smtp://ana:secret@mail.example?requireTLS=true",
        "smtp://ana:%zzsecret@mail.example",
        "smtp://ana:secret${nowhere}@mail.example",
        "smtp://ana:secret#{1+}@mail.example"
      })
  void does_not_start_on_a_malformed_server_and_never_prints_it(String smtpUrl) {
    assertStartNames("SMTP_URL must be", "SMTP_URL=" + smtpUrl, MAIL_FROM);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "secret",
        "myGame <secret>",
        "a@secret.example, b@secret.example",
        "secret${nowhere} <a@b.example>"
      })
  void does_not_start_on_a_malformed_sender_and_never_prints_it(String from) {
    assertStartNames("MAIL_FROM must be", SMTP_URL, "MAIL_FROM=" + from);
  }

  @ParameterizedTest
  @CsvSource({
    "smtp://mail.example, mail.example, 587, false",
    "smtps://mail.example, mail.example, 465, true",
    "smtp://mail_host:1025, mail_host, 1025, false",
    "smtps://mail.example:2465/, mail.example, 2465, true"
  })
  void reads_the_server_as_hono_does(String smtpUrl, String host, int port, String isTls) {
    JavaMailSenderImpl sender = SmtpConfiguration.senderTo(smtpUrl);

    assertThat(sender.getHost()).isEqualTo(host);
    assertThat(sender.getPort()).isEqualTo(port);
    assertThat(sender.getJavaMailProperties()).containsEntry("mail.smtp.ssl.enable", isTls);
  }

  @ParameterizedTest
  @CsvSource({
    "smtp://ana%40a.example:p%3Aw%2B1@mail.example, ana@a.example, p:w+1",
    "smtp://ana@a.example:p^w+x@mail.example, ana@a.example, p^w+x",
    "smtp://ana:p:q@mail.example, ana, p:q",
    "smtp://ana@mail.example, ana, ''"
  })
  void reads_the_credentials_as_hono_does(String smtpUrl, String user, String password) {
    JavaMailSenderImpl sender = SmtpConfiguration.senderTo(smtpUrl);

    assertThat(sender.getUsername()).isEqualTo(user);
    assertThat(sender.getPassword()).isEqualTo(password);
  }

  @Test
  void signs_in_to_no_server_whose_url_names_no_user() {
    assertThat(SmtpConfiguration.senderTo("smtp://mail.example").getUsername()).isNull();
  }

  @Test
  void waits_three_seconds_at_most_for_each_step_and_encrypts_when_the_server_offers_it() {
    Properties settings = SmtpConfiguration.senderTo("smtp://mail.example").getJavaMailProperties();

    assertThat(settings)
        .containsEntry("mail.smtp.connectiontimeout", "3000")
        .containsEntry("mail.smtp.timeout", "3000")
        .containsEntry("mail.smtp.writetimeout", "3000")
        .containsEntry("mail.smtp.starttls.enable", "true");
  }

  private void assertStartNames(String variable, String... values) {
    application
        .withPropertyValues(values)
        .run(context ->
            assertThat(context)
                .getFailure()
                .hasStackTraceContaining(variable)
                .extracting(SmtpConfigurationTest::stackTraceOf)
                .asString()
                .doesNotContain("secret"));
  }

  private static String stackTraceOf(Throwable failure) {
    return Throwables.getStackTrace(failure);
  }
}
