package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.platform.infrastructure.concurrent.AfterResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PendingResetRequestsTest extends SharedPostgres {

  private static final int CAP = 5;
  private static final Duration SETTLES_WITHIN = Duration.ofSeconds(10);
  private static final HeldMailer HELD_MAILER = new HeldMailer();

  @TestBean private Mailer mailer;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final AfterResponse afterResponse;

  PendingResetRequestsTest(MockMvcTester mvc, JdbcClient jdbc, AfterResponse afterResponse) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.afterResponse = afterResponse;
  }

  static Mailer mailer() {
    return HELD_MAILER;
  }

  private static final class HeldMailer implements Mailer {

    private final Semaphore reached = new Semaphore(0);
    private final Semaphore released = new Semaphore(0);
    private final List<String> readers = new CopyOnWriteArrayList<>();

    @Override
    public MailDelivery send(Mail mail) {
      readers.add(mail.to());
      reached.release();
      released.acquireUninterruptibly();
      throw new IllegalStateException(mail.to() + " refused " + mail.text());
    }

    void forgetEarlierMails() {
      readers.clear();
      reached.drainPermits();
    }

    boolean holds(int mails) throws InterruptedException {
      return reached.tryAcquire(mails, SETTLES_WITHIN.toSeconds(), TimeUnit.SECONDS);
    }
  }

  @BeforeEach
  void hold_the_mails_of_five_requests() throws InterruptedException {
    HELD_MAILER.forgetEarlierMails();
    AccountRows.clear(jdbc);
    AccountRows.register(
        jdbc,
        new Player(
            AccountRows.ANA,
            "ana@example.com",
            Scaffold.ES,
            0,
            Instant.parse("2026-12-20T08:00:00Z")));
    IntStream.range(0, CAP).forEach(_ -> askForALink());
    assertThat(HELD_MAILER.holds(CAP)).isTrue();
  }

  @AfterEach
  void release_the_mails_still_held() {
    releaseTheMails();
  }

  @Test
  void a_sixth_request_is_answered_as_the_first_five_are() {
    assertThat(askForALink()).isEqualTo(202);
  }

  @Test
  void a_sixth_request_mails_nothing() {
    askForALink();

    releaseTheMails();

    assertThat(HELD_MAILER.readers).hasSize(CAP);
  }

  @Test
  void a_sixth_request_is_logged_as_dropped_without_its_email(CapturedOutput output) {
    askForALink();

    assertThat(output).contains("deferred work dropped").doesNotContain("@example.com");
  }

  @Test
  void a_request_that_throws_is_logged_by_its_failures_class_alone(CapturedOutput output) {
    releaseTheMails();

    assertThat(output)
        .contains("reset request IllegalStateException")
        .doesNotContain("@example.com", "reset-password?token=");
  }

  private void releaseTheMails() {
    HELD_MAILER.released.release(2 * CAP);
    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
    HELD_MAILER.released.drainPermits();
  }

  private int askForALink() {
    return mvc.post()
        .uri("/auth/forgot-password")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"ana@example.com\"}")
        .exchange()
        .getResponse()
        .getStatus();
  }
}
