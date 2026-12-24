package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.CountedRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudget;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudgetSpentException;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.InMemoryFeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdmitSentenceFeedbackTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));
  private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");
  private static final Duration A_DAY = Duration.ofHours(24);
  private static final FeedbackBudget TWO_A_PLAYER_AND_FOUR_A_GAME = new FeedbackBudget(2, 4);
  private static final SentenceFeedback CORRECTED =
      new CorrectedSentence("I study English on Mondays.");

  private Instant now = NOW;
  private Duration waitForTheLock = Duration.ZERO;
  private final InMemoryPlayerRepository players =
      new InMemoryPlayerRepository() {
        @Override
        public void lock(PlayerId id) {
          now = now.plus(waitForTheLock);
        }
      };
  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryFeedbackRequestRepository requests =
      new InMemoryFeedbackRequestRepository();
  private final InstantSource currentTime = () -> now;
  private final AdmitSentenceFeedback admitSentenceFeedback =
      new AdmitSentenceFeedback(
          lessons,
          players,
          requests,
          TWO_A_PLAYER_AND_FOUR_A_GAME,
          currentTime.withZone(ZoneOffset.UTC));

  @BeforeEach
  void teach_home() {
    var home =
        new LessonWord(
            "home",
            List.of("home"),
            "hogar",
            "the place where you live",
            new WordFrame("This is my home.", "This is my ____."),
            List.of());
    lessons.addLesson(new Lesson("lesson-1", "Home", LessonTopic.WORK, List.of(home)));
  }

  @Test
  void a_word_no_lesson_teaches_is_refused() {
    assertThatThrownBy(() -> askAbout("castle", "I live in a castle."))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_stored_answer_is_not_served_for_a_word_no_lesson_teaches() {
    answerBrunosSentence();

    assertThatThrownBy(() -> askAbout("castle", "I study English on Monday."))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_word_no_lesson_teaches_is_refused_before_a_spent_budget() {
    recordAskedBy(ANA, hoursAgo(10), hoursAgo(5));

    assertThatThrownBy(() -> askAbout("castle", "I live in a castle."))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_request_within_both_budgets_is_admitted_as_the_learner_wrote_it() {
    FeedbackRequest admitted = admitForAna("I study English on Monday.");

    assertThat(admitted.playerId()).isEqualTo(ANA);
    assertThat(admitted.wordId()).isEqualTo("home");
    assertThat(admitted.sentence().text()).isEqualTo("I study English on Monday.");
    assertThat(admitted.askedAt()).isEqualTo(NOW);
  }

  @Test
  void an_admitted_request_is_counted_before_any_service_is_asked() {
    admitForAna("I study English on Monday.");

    assertThat(countedRequests()).containsExactly(new CountedRequest(ANA, NOW));
  }

  @Test
  void an_admitted_request_is_the_one_whose_answer_is_found_again() {
    FeedbackRequest admitted = admitForAna("I study English on Monday.");

    requests.recordEnd(admitted.id(), answered());

    assertThat(requests.findAnswer("i study english on monday .")).contains(CORRECTED);
  }

  @Test
  void a_stored_answer_is_served_to_another_player_who_wrote_the_same() {
    answerBrunosSentence();

    assertThat(ask("i study english on monday .")).isEqualTo(new StoredFeedback(CORRECTED));
  }

  @Test
  void a_stored_answer_is_not_counted() {
    answerBrunosSentence();

    ask("i study english on monday .");

    assertThat(countedRequests()).extracting(CountedRequest::playerId).containsExactly(BRUNO);
  }

  @Test
  void a_stored_answer_is_served_when_both_budgets_are_spent() {
    answerBrunosSentence();
    recordAskedBy(BRUNO, hoursAgo(5));
    recordAskedBy(ANA, hoursAgo(4), hoursAgo(3));

    assertThat(ask("I study English on Monday.")).isEqualTo(new StoredFeedback(CORRECTED));
  }

  @Test
  void a_player_who_spent_theirs_is_refused_until_their_own_oldest_request_leaves_the_window() {
    recordAskedBy(BRUNO, hoursAgo(20));
    recordAskedBy(ANA, hoursAgo(10), hoursAgo(5));

    assertThat(refusedUntil()).isEqualTo(hoursAgo(10).plus(A_DAY));
  }

  @Test
  void a_player_with_one_request_left_is_admitted_whatever_the_others_asked() {
    recordAskedBy(BRUNO, hoursAgo(20), hoursAgo(19));
    recordAskedBy(ANA, hoursAgo(10));

    assertThat(admitForAna("I study English.").playerId()).isEqualTo(ANA);
  }

  @Test
  void the_game_refuses_a_player_who_asked_nothing_until_its_oldest_request_leaves_the_window() {
    recordAskedBy(BRUNO, hoursAgo(5), hoursAgo(20), hoursAgo(19), hoursAgo(6));

    assertThat(refusedUntil()).isEqualTo(hoursAgo(20).plus(A_DAY));
  }

  @Test
  void a_player_is_refused_until_the_later_opening_when_both_budgets_are_spent() {
    recordAskedBy(BRUNO, hoursAgo(20), hoursAgo(19));
    recordAskedBy(ANA, hoursAgo(10), hoursAgo(5));

    assertThat(refusedUntil()).isEqualTo(hoursAgo(10).plus(A_DAY));
  }

  @Test
  void a_request_counts_until_a_millisecond_before_its_24_hours_end() {
    recordAskedBy(ANA, hoursAgo(24).plusMillis(1), hoursAgo(5));

    assertThat(refusedUntil()).isEqualTo(NOW.plusMillis(1));
  }

  @Test
  void a_request_stops_counting_24_hours_after_it_was_asked() {
    recordAskedBy(ANA, hoursAgo(24), hoursAgo(5));

    assertThat(admitForAna("I study English.").askedAt()).isEqualTo(NOW);
  }

  @Test
  void a_request_whose_call_failed_still_counts() {
    recordAskedBy(ANA, hoursAgo(5));
    FeedbackRequest failed = admitForAna("I study English.");
    requests.recordEnd(failed.id(), new FeedbackFailure("TimedOut"));

    assertThat(refusedUntil()).isEqualTo(hoursAgo(5).plus(A_DAY));
  }

  @Test
  void a_refused_request_is_not_stored() {
    recordAskedBy(ANA, hoursAgo(10), hoursAgo(5));

    assertThat(refusedUntil()).isNotNull();
    assertThat(countedRequests())
        .containsExactly(
            new CountedRequest(ANA, hoursAgo(10)), new CountedRequest(ANA, hoursAgo(5)));
  }

  @Test
  void the_window_is_measured_once_the_player_is_locked() {
    recordAskedBy(ANA, hoursAgo(23), hoursAgo(5));
    waitForTheLock = Duration.ofHours(1);

    assertThat(admitForAna("I study English.").askedAt()).isEqualTo(NOW.plus(waitForTheLock));
  }

  private FeedbackAdmission ask(String sentence) {
    return askAbout("home", sentence);
  }

  private FeedbackAdmission askAbout(String wordId, String sentence) {
    return admitSentenceFeedback.execute(
        new AdmitSentenceFeedbackCommand(ANA, wordId, OwnSentence.of(sentence)));
  }

  private FeedbackRequest admitForAna(String sentence) {
    FeedbackAdmission admission = ask(sentence);
    assertThat(admission).isInstanceOf(AdmittedRequest.class);
    return ((AdmittedRequest) admission).request();
  }

  private Instant refusedUntil() {
    FeedbackBudgetSpentException refusal =
        catchThrowableOfType(
            FeedbackBudgetSpentException.class, () -> ask("One sentence too many."));
    assertThat(refusal).as("the refusal of the request").isNotNull();
    return refusal.nextAt();
  }

  private void answerBrunosSentence() {
    var request =
        new FeedbackRequest(
            UUID.randomUUID(),
            BRUNO,
            "school",
            OwnSentence.of("I study English on Monday."),
            hoursAgo(6));
    requests.record(request);
    requests.recordEnd(request.id(), answered());
  }

  private void recordAskedBy(PlayerId playerId, Instant... askedAt) {
    for (Instant instant : askedAt) {
      requests.record(
          new FeedbackRequest(
              UUID.randomUUID(), playerId, "home", OwnSentence.of("I go home."), instant));
    }
  }

  private List<CountedRequest> countedRequests() {
    return requests.requestsAfter(Instant.EPOCH);
  }

  private static Instant hoursAgo(int hours) {
    return NOW.minus(Duration.ofHours(hours));
  }

  private static FeedbackAnswer answered() {
    return new FeedbackAnswer(
        CORRECTED, "openai/gpt-oss-120b", "sentence-feedback-1", "gpt-oss-120b-0805", 400, 100, 80);
  }
}
