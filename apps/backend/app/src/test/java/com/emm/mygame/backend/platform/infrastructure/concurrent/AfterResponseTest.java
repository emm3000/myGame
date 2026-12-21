package com.emm.mygame.backend.platform.infrastructure.concurrent;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.server.context.WebServerApplicationContext;

@ExtendWith(OutputCaptureExtension.class)
class AfterResponseTest {

  private static final Duration SETTLES_WITHIN = Duration.ofSeconds(5);

  private final AfterResponse afterResponse = new AfterResponse(SETTLES_WITHIN);
  private final List<HeldWork> held = new ArrayList<>();

  @AfterEach
  void release_what_a_test_still_holds() {
    held.forEach(HeldWork::release);
  }

  @Test
  void a_sixth_piece_of_work_never_starts() {
    holdWork(5);
    HeldWork sixth = deferHeldWork();

    held.forEach(HeldWork::release);

    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
    assertThat(sixth.hasStarted()).isFalse();
  }

  @Test
  void a_sixth_piece_of_work_is_logged_as_dropped(CapturedOutput output) {
    holdWork(5);

    deferHeldWork();

    assertThat(output).contains("deferred work dropped");
  }

  @Test
  void the_next_piece_of_work_is_taken_once_one_ends() throws InterruptedException {
    holdWork(5);
    held.getFirst().releaseAndEnd();

    assertThat(deferHeldWork().startsSoon()).isTrue();
  }

  @Test
  void the_next_piece_of_work_is_taken_once_one_throws() throws InterruptedException {
    holdWork(4);
    var throwing = new HeldWork();
    afterResponse.defer(
        "reset request",
        () -> {
          throwing.run();
          throw new IllegalStateException("ana@example.com refused");
        });
    throwing.started().releaseAndEnd();

    assertThat(deferHeldWork().startsSoon()).isTrue();
  }

  @Test
  void work_that_throws_is_logged_by_its_name_and_its_failures_class(CapturedOutput output) {
    afterResponse.defer("reset request", AfterResponseTest::refuseAna);

    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
    assertThat(output).contains("reset request IllegalStateException");
  }

  @Test
  void work_that_throws_never_prints_its_failures_message(CapturedOutput output) {
    afterResponse.defer("reset request", AfterResponseTest::refuseAna);

    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).isTrue();
    assertThat(output).doesNotContain("ana@example.com");
  }

  @Test
  void work_still_held_when_the_wait_ends_has_not_settled() {
    holdWork(1);

    assertThat(afterResponse.settlesWithin(Duration.ZERO)).isFalse();
  }

  @Test
  void a_stop_gives_up_on_held_work_at_its_bound_and_logs_how_much(CapturedOutput output) {
    var impatient = new AfterResponse(Duration.ZERO);
    var work = new HeldWork();
    held.add(work);
    impatient.defer("reset request", work);

    impatient.stop();

    assertThat(output).contains("shutdown DeferredWorkAbandoned 1");
  }

  @Test
  void the_work_is_waited_for_once_the_web_server_has_stopped() {
    assertThat(afterResponse.getPhase())
        .isLessThan(WebServerApplicationContext.START_STOP_LIFECYCLE_PHASE);
  }

  private void holdWork(int pieces) {
    Stream.generate(this::deferHeldWork).limit(pieces).forEach(HeldWork::started);
  }

  private HeldWork deferHeldWork() {
    var work = new HeldWork();
    held.add(work);
    afterResponse.defer("reset request", work);
    return work;
  }

  private static void refuseAna() {
    throw new IllegalStateException("ana@example.com refused");
  }
}
