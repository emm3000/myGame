package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudget;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudgetSpentException;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class AdmitSentenceFeedbackTransactionTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  @TestBean private Clock clock;
  @TestBean private FeedbackBudget budget;

  private final AdmitSentenceFeedback admitSentenceFeedback;
  private final FeedbackRequestRepository requests;
  private final PlayerRepository players;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  AdmitSentenceFeedbackTransactionTest(
      AdmitSentenceFeedback admitSentenceFeedback,
      FeedbackRequestRepository requests,
      PlayerRepository players,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.admitSentenceFeedback = admitSentenceFeedback;
    this.requests = requests;
    this.players = players;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  static FeedbackBudget budget() {
    return new FeedbackBudget(1, 30);
  }

  @BeforeEach
  void register_ana_with_one_request_left() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void of_two_requests_at_once_with_one_left_the_second_is_refused() {
    Race<FeedbackAdmission> race =
        race(
            transactions,
            jdbc,
            () -> ask("I go to school."),
            () -> CompletableFuture.supplyAsync(() -> ask("I go home.")));

    assertThat(race.second())
        .failsWithin(SECOND_ENDS_WITHIN)
        .withThrowableThat()
        .havingCause()
        .isInstanceOf(FeedbackBudgetSpentException.class);
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(storedSentences()).containsExactly("I go to school.");
  }

  @Test
  void a_stored_answer_does_not_wait_for_the_player_to_be_unlocked() {
    answer((AdmittedRequest) ask("I go home."));

    Race<FeedbackAdmission> race =
        race(
            transactions,
            jdbc,
            () -> players.lock(AccountRows.ANA),
            () -> CompletableFuture.supplyAsync(() -> ask("I go home.")));

    assertThat(race.waitingStatement()).isEmpty();
    assertThat(race.second())
        .succeedsWithin(SECOND_ENDS_WITHIN)
        .isEqualTo(new StoredFeedback(new NaturalSentence()));
  }

  @Test
  void a_refused_request_stores_nothing() {
    ask("I go to school.");

    assertThat(catchThrowable(() -> ask("I go home.")))
        .isInstanceOf(FeedbackBudgetSpentException.class);

    assertThat(storedSentences()).containsExactly("I go to school.");
  }

  @Test
  void neither_the_log_nor_the_refusal_says_a_text_of_the_learner(CapturedOutput output) {
    ask("My private sentence.");

    Throwable refusal = catchThrowable(() -> ask("My private diary."));

    assertThat(refusal).isInstanceOf(FeedbackBudgetSpentException.class);
    assertThat(Throwables.getStackTrace(refusal)).doesNotContainIgnoringCase("my private");
    assertThat(output.getAll()).doesNotContainIgnoringCase("my private");
  }

  private FeedbackAdmission ask(String sentence) {
    return admitSentenceFeedback.execute(
        new AdmitSentenceFeedbackCommand(AccountRows.ANA, "lesson-1-1", OwnSentence.of(sentence)));
  }

  private void answer(AdmittedRequest admitted) {
    requests.recordEnd(
        admitted.request().id(),
        new FeedbackAnswer(new NaturalSentence(), "model", "prompt", "served", 400, 100, 80));
  }

  private List<String> storedSentences() {
    return jdbc.sql("select sentence from sentence_feedback_requests").query(String.class).list();
  }
}
