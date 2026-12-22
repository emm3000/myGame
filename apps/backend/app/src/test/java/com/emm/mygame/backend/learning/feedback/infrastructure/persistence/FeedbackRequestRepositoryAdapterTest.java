package com.emm.mygame.backend.learning.feedback.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequestRepositoryContractTest;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class FeedbackRequestRepositoryAdapterTest extends SharedPostgres {

  private static final UUID REQUEST_ID = new UUID(1, 1);
  private static final Instant ASKED_AT = Instant.parse("2026-12-04T12:00:00.123Z");
  private static final String[] PRIVATE_TEXTS = {
    "My private sentence", "my private sentence", "My private correction"
  };

  private final FeedbackRequestRepository requests;
  private final JdbcClient jdbc;

  FeedbackRequestRepositoryAdapterTest(FeedbackRequestRepository requests, JdbcClient jdbc) {
    this.requests = requests;
    this.jdbc = jdbc;
  }

  @BeforeEach
  void register_ana() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void stores_every_column_of_a_request_with_no_end() {
    requests.record(requestFor("home", ASKED_AT));

    Map<String, Object> row = onlyRow();
    assertThat(row.get("id")).isEqualTo(REQUEST_ID);
    assertThat(row.get("player_id")).isEqualTo(AccountRows.ANA.value());
    assertThat(row.get("word_id")).isEqualTo("home");
    assertThat(row.get("sentence")).isEqualTo("My private sentence");
    assertThat(row.get("reading")).isEqualTo("my private sentence");
    assertThat(row.get("asked_at")).isEqualTo(Timestamp.from(ASKED_AT));
    assertThat(row.get("kind")).isNull();
    assertThat(row.get("failure")).isNull();
  }

  @Test
  void stores_every_column_of_an_answer() {
    requests.record(requestFor("home", ASKED_AT));

    requests.recordEnd(REQUEST_ID, correctedBy("openai/gpt-oss-120b"));

    Map<String, Object> row = onlyRow();
    assertThat(row.get("kind")).isEqualTo("corrected");
    assertThat(row.get("correction")).isEqualTo("My private correction");
    assertThat(row.get("model_id")).isEqualTo("openai/gpt-oss-120b");
    assertThat(row.get("prompt_id")).isEqualTo("sentence-feedback-1");
    assertThat(row.get("served_model")).isEqualTo("gpt-oss-120b-0805");
    assertThat(row.get("prompt_tokens")).isEqualTo(400);
    assertThat(row.get("cached_tokens")).isEqualTo(100);
    assertThat(row.get("completion_tokens")).isEqualTo(80);
    assertThat(row.get("failure")).isNull();
  }

  @Test
  void stores_the_name_of_a_failure() {
    requests.record(requestFor("home", ASKED_AT));

    requests.recordEnd(REQUEST_ID, new FeedbackFailure("TimedOut"));

    assertThat(onlyRow().get("failure")).isEqualTo("TimedOut");
  }

  @Test
  void stores_no_digit_below_the_millisecond() {
    requests.record(requestFor("home", ASKED_AT.plusNanos(999_000)));

    assertThat(onlyRow().get("asked_at")).isEqualTo(Timestamp.from(ASKED_AT));
  }

  @Test
  void says_no_text_of_the_learner_when_the_table_refuses_a_request(CapturedOutput output) {
    FeedbackRequest requestOfNoWord = requestFor(null, ASKED_AT);

    assertThatThrownBy(() -> requests.record(requestOfNoWord))
        .isInstanceOf(DataIntegrityViolationException.class)
        .extracting(Throwables::getStackTrace)
        .asString()
        .doesNotContain(PRIVATE_TEXTS);
    assertThat(output).doesNotContain(PRIVATE_TEXTS);
  }

  @Test
  void says_no_text_of_the_learner_when_a_check_of_the_table_refuses_an_answer(
      CapturedOutput output) {
    requests.record(requestFor("home", ASKED_AT));
    FeedbackAnswer answerOfNoModel = correctedBy(null);

    assertThatThrownBy(() -> requests.recordEnd(REQUEST_ID, answerOfNoModel))
        .isInstanceOf(DataIntegrityViolationException.class)
        .extracting(Throwables::getStackTrace)
        .asString()
        .doesNotContain(PRIVATE_TEXTS);
    assertThat(output).doesNotContain(PRIVATE_TEXTS);
  }

  private static FeedbackRequest requestFor(String wordId, Instant askedAt) {
    return new FeedbackRequest(
        REQUEST_ID, AccountRows.ANA, wordId, OwnSentence.of("My private sentence"), askedAt);
  }

  private static FeedbackAnswer correctedBy(String modelId) {
    return new FeedbackAnswer(
        new CorrectedSentence("My private correction"),
        modelId,
        "sentence-feedback-1",
        "gpt-oss-120b-0805",
        400,
        100,
        80);
  }

  private Map<String, Object> onlyRow() {
    return jdbc.sql("select * from sentence_feedback_requests").query().singleRow();
  }

  @Nested
  class OnPostgres extends FeedbackRequestRepositoryContractTest {

    @BeforeEach
    void register_bruno() {
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected FeedbackRequestRepository requests() {
      return requests;
    }
  }
}
