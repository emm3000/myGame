package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import com.emm.mygame.backend.learning.reviews.domain.LoggedAnswer;
import com.emm.mygame.backend.learning.reviews.domain.ReviewLog;
import com.emm.mygame.backend.learning.reviews.domain.ReviewLogContractTest;
import com.emm.mygame.backend.learning.reviews.domain.ReviewLogEntry;
import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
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
class ReviewLogAdapterTest extends SharedPostgres {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00.123Z");
  private static final Instant STABLE_AT = Instant.parse("2026-11-12T09:10:00.456Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-11-23T09:10:00.789Z");

  private static final MemoryCard STABLE =
      new CardInReview(
          ENTERED_AT, new RecalledMemory(10.971, 2.1043, STABLE_AT, MemoryRating.EASY), true);

  private final ReviewLog reviewLog;
  private final JdbcClient jdbc;

  ReviewLogAdapterTest(ReviewLog reviewLog, JdbcClient jdbc) {
    this.reviewLog = reviewLog;
    this.jdbc = jdbc;
  }

  @BeforeEach
  void register_ana() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void stores_every_column_of_a_first_review() {
    var recognized = new RecalledMemory(0.1 + 0.2, 2.1181, ENTERED_AT, MemoryRating.GOOD);
    var answer = new LoggedAnswer("school", null, false, "I walk to school every day.", null);

    reviewLog.append(
        new ReviewLogEntry(
            AccountRows.ANA,
            "school",
            ENTERED_AT,
            answer,
            MemoryRating.GOOD,
            new EnteredCard(ENTERED_AT),
            new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, recognized, false)));

    Map<String, Object> row = onlyRow();
    assertThat(row.get("player_id")).isEqualTo(AccountRows.ANA.value());
    assertThat(row.get("word_id")).isEqualTo("school");
    assertThat(row.get("reviewed_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("format")).isEqualTo("recognition");
    assertThat(row.get("answer")).isEqualTo("school");
    assertThat(row.get("near_miss_answer")).isNull();
    assertThat(row.get("hint_shown")).isEqualTo(false);
    assertThat(row.get("rating")).isEqualTo("good");
    assertThat(row.get("elapsed_days")).isNull();
    assertThat(row.get("shown_frame")).isEqualTo("I walk to school every day.");
    assertThat(row.get("sentence_grade")).isNull();
    assertThat(row.get("before_state")).isEqualTo("learning");
    assertThat(row.get("before_step")).isEqualTo(0);
    assertThat(row.get("before_stability")).isNull();
    assertThat(row.get("before_difficulty")).isNull();
    assertThat(row.get("before_last_review_at")).isNull();
    assertThat(row.get("before_last_rating")).isNull();
    assertThat(row.get("before_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("before_retained_at")).isNull();
    assertThat(row.get("after_state")).isEqualTo("learning");
    assertThat(row.get("after_step")).isEqualTo(1);
    assertThat(row.get("after_stability")).isEqualTo(0.30000000000000004);
    assertThat(row.get("after_difficulty")).isEqualTo(2.1181);
    assertThat(row.get("after_last_review_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("after_last_rating")).isEqualTo("good");
    assertThat(row.get("after_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("after_retained_at")).isNull();
  }

  @Test
  void stores_every_column_of_a_lapse() {
    var unstable = new RecalledMemory(3.5, 2.1043, STABLE_AT, MemoryRating.HARD);
    var forgotten = new RecalledMemory(0.6077, 5.3, REVIEWED_AT, MemoryRating.AGAIN);
    var answer = new LoggedAnswer("Skull ", "scool", true, "I walk to ____ every day.", null);

    reviewLog.append(
        new ReviewLogEntry(
            AccountRows.ANA,
            "school",
            REVIEWED_AT,
            answer,
            MemoryRating.AGAIN,
            new CardInReview(ENTERED_AT, unstable, true),
            new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, forgotten, false)));

    Map<String, Object> row = onlyRow();
    assertThat(row.get("reviewed_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
    assertThat(row.get("format")).isEqualTo("recall");
    assertThat(row.get("answer")).isEqualTo("Skull ");
    assertThat(row.get("near_miss_answer")).isEqualTo("scool");
    assertThat(row.get("hint_shown")).isEqualTo(true);
    assertThat(row.get("rating")).isEqualTo("again");
    assertThat(row.get("elapsed_days")).isEqualTo(11);
    assertThat(row.get("shown_frame")).isEqualTo("I walk to ____ every day.");
    assertThat(row.get("sentence_grade")).isNull();
    assertThat(row.get("before_state")).isEqualTo("review");
    assertThat(row.get("before_step")).isNull();
    assertThat(row.get("before_stability")).isEqualTo(3.5);
    assertThat(row.get("before_difficulty")).isEqualTo(2.1043);
    assertThat(row.get("before_last_review_at")).isEqualTo(Timestamp.from(STABLE_AT));
    assertThat(row.get("before_last_rating")).isEqualTo("hard");
    assertThat(row.get("before_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("before_retained_at")).isEqualTo(Timestamp.from(STABLE_AT));
    assertThat(row.get("after_state")).isEqualTo("relearning");
    assertThat(row.get("after_step")).isEqualTo(0);
    assertThat(row.get("after_stability")).isEqualTo(0.6077);
    assertThat(row.get("after_difficulty")).isEqualTo(5.3);
    assertThat(row.get("after_last_review_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
    assertThat(row.get("after_last_rating")).isEqualTo("again");
    assertThat(row.get("after_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("after_retained_at")).isNull();
  }

  @Test
  void stores_every_column_of_a_graded_sentence() {
    var retained = new RecalledMemory(46.3169, 2.0975, REVIEWED_AT, MemoryRating.HARD);
    var answer =
        new LoggedAnswer(
            "I walk to the school.", null, false, "I walk to school.", SentenceGrade.CLOSE);

    reviewLog.append(
        new ReviewLogEntry(
            AccountRows.ANA,
            "school",
            REVIEWED_AT,
            answer,
            MemoryRating.HARD,
            STABLE,
            new CardInReview(ENTERED_AT, retained, true)));

    Map<String, Object> row = onlyRow();
    assertThat(row.get("format")).isEqualTo("sentence");
    assertThat(row.get("answer")).isEqualTo("I walk to the school.");
    assertThat(row.get("near_miss_answer")).isNull();
    assertThat(row.get("hint_shown")).isEqualTo(false);
    assertThat(row.get("rating")).isEqualTo("hard");
    assertThat(row.get("elapsed_days")).isEqualTo(11);
    assertThat(row.get("shown_frame")).isEqualTo("I walk to school.");
    assertThat(row.get("sentence_grade")).isEqualTo("close");
    assertThat(row.get("before_state")).isEqualTo("review");
    assertThat(row.get("before_step")).isNull();
    assertThat(row.get("before_stability")).isEqualTo(10.971);
    assertThat(row.get("before_difficulty")).isEqualTo(2.1043);
    assertThat(row.get("before_last_review_at")).isEqualTo(Timestamp.from(STABLE_AT));
    assertThat(row.get("before_last_rating")).isEqualTo("easy");
    assertThat(row.get("before_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("before_retained_at")).isEqualTo(Timestamp.from(STABLE_AT));
    assertThat(row.get("after_state")).isEqualTo("review");
    assertThat(row.get("after_step")).isNull();
    assertThat(row.get("after_stability")).isEqualTo(46.3169);
    assertThat(row.get("after_difficulty")).isEqualTo(2.0975);
    assertThat(row.get("after_last_review_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
    assertThat(row.get("after_last_rating")).isEqualTo("hard");
    assertThat(row.get("after_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
    assertThat(row.get("after_retained_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
  }

  @Test
  void stores_no_digit_below_the_millisecond() {
    Instant reviewedAt = REVIEWED_AT.plusNanos(999_000);
    var reviewed = new RecalledMemory(46.3169, 2.0975, reviewedAt, MemoryRating.GOOD);

    reviewLog.append(
        new ReviewLogEntry(
            AccountRows.ANA,
            "school",
            reviewedAt,
            new LoggedAnswer("I walk to school.", null, false, null, null),
            MemoryRating.GOOD,
            STABLE,
            new CardInReview(ENTERED_AT.plusNanos(999_000), reviewed, true)));

    Map<String, Object> row = onlyRow();
    assertThat(row.get("reviewed_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
    assertThat(row.get("after_last_review_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
    assertThat(row.get("after_retained_at")).isEqualTo(Timestamp.from(REVIEWED_AT));
    assertThat(row.get("after_entered_at")).isEqualTo(Timestamp.from(ENTERED_AT));
  }

  @Test
  void says_no_text_of_the_learner_when_the_database_refuses_a_review(CapturedOutput output) {
    var nobody = new PlayerId(new UUID(0, 9));
    var answer = new LoggedAnswer("my private answer", "my near miss", false, null, null);
    var refused =
        new ReviewLogEntry(
            nobody, "school", REVIEWED_AT, answer, MemoryRating.GOOD, STABLE, STABLE);

    assertThatThrownBy(() -> reviewLog.append(refused))
        .isInstanceOf(DataIntegrityViolationException.class)
        .extracting(Throwables::getStackTrace)
        .asString()
        .doesNotContain("my private answer", "my near miss");
    assertThat(output).doesNotContain("my private answer", "my near miss");
  }

  private Map<String, Object> onlyRow() {
    return jdbc.sql("select * from review_log").query().singleRow();
  }

  @Nested
  class OnPostgres extends ReviewLogContractTest {

    @BeforeEach
    void register_bruno() {
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected ReviewLog reviewLog() {
      return reviewLog;
    }

    @Override
    protected List<String> loggedAnswersOf(PlayerId playerId) {
      return jdbc.sql("select answer from review_log where player_id = ? order by id")
          .param(playerId.value())
          .query(String.class)
          .list();
    }
  }
}
