package com.emm.mygame.backend.learning.words.application.readlearnerwords;

import static com.emm.mygame.backend.learning.memory.domain.MemoryRating.AGAIN;
import static com.emm.mygame.backend.learning.memory.domain.MemoryRating.GOOD;
import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.InMemoryFrameCatalog;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.words.domain.InMemoryLearnerWordsReader;
import com.emm.mygame.backend.learning.words.domain.LearnerWord;
import com.emm.mygame.backend.learning.words.domain.LearnerWords;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsRule;
import com.emm.mygame.backend.learning.words.domain.LoggedRating;
import com.emm.mygame.backend.learning.words.domain.StoredLearnerWords;
import com.emm.mygame.backend.learning.words.domain.WordsToWorkOnTerms;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReadLearnerWordsTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant BEFORE_THE_READ = Instant.parse("2026-12-20T08:00:00Z");
  private static final Duration READ_TIME = Duration.ofSeconds(2);
  private static final int KEPT_SECONDS_BEFORE_DUE = 28_800;
  private static final WordsToWorkOnTerms TWO_MISSES_IN_THREE_REVIEWS =
      new WordsToWorkOnTerms(2, 3, 10);

  private Instant now = BEFORE_THE_READ;

  private final InMemoryLearnerWordsReader learnerWords =
      new InMemoryLearnerWordsReader() {
        @Override
        public Optional<StoredLearnerWords> find(PlayerId playerId, int reviewsPerWord) {
          now = now.plus(READ_TIME);
          return super.find(playerId, reviewsPerWord);
        }
      };

  private final Clock movingClock = ((InstantSource) () -> now).withZone(ZoneOffset.UTC);

  @Test
  void a_word_is_kept_or_shown_by_the_instant_before_the_read() {
    holdSchoolDueIn(Duration.ofSeconds(KEPT_SECONDS_BEFORE_DUE));

    assertThat(read().words()).extracting(LearnerWord::wordId).containsExactly("school");
  }

  @Test
  void a_miss_before_the_last_reviews_of_the_terms_does_not_count() {
    holdSchoolDueIn(Duration.ofHours(20));
    learnerWords.log(
        ANA,
        "school",
        List.of(
            new LoggedRating(AGAIN, Instant.parse("2026-12-16T08:00:00Z")),
            new LoggedRating(GOOD, Instant.parse("2026-12-17T08:00:00Z")),
            new LoggedRating(AGAIN, Instant.parse("2026-12-18T08:00:00Z")),
            new LoggedRating(GOOD, Instant.parse("2026-12-19T08:00:00Z"))));

    assertThat(read().toWorkOn().shown()).isEmpty();
  }

  private void holdSchoolDueIn(Duration timeToDue) {
    Instant lastReviewAt = BEFORE_THE_READ.plus(timeToDue).minus(Duration.ofDays(1));
    var memory = new RecalledMemory(1, 5, lastReviewAt, GOOD);
    var card = new CardInReview(Instant.parse("2026-12-15T08:00:00Z"), memory, false);
    learnerWords.register(ANA, Scaffold.ES);
    learnerWords.hold(ANA, List.of(new HeldCard("school", card)));
  }

  private LearnerWords read() {
    return new ReadLearnerWords(learnerWords, rule(), TWO_MISSES_IN_THREE_REVIEWS, movingClock)
        .execute(new ReadLearnerWordsCommand(ANA));
  }

  private static LearnerWordsRule rule() {
    var lessons = new InMemoryLessonCatalog();
    var school =
        new LessonWord(
            "school",
            List.of("school"),
            "escuela",
            "a place where children learn",
            new WordFrame("We're at school.", "We're at ____."),
            List.of());
    lessons.addLesson(
        new Lesson("lesson-1", "Around town", LessonTopic.DAY_TO_DAY, List.of(school)));
    return new LearnerWordsRule(
        lessons,
        new InMemoryFrameCatalog(),
        new KeptWordRule(MemoryTerms.DEFAULT, KEPT_SECONDS_BEFORE_DUE),
        TWO_MISSES_IN_THREE_REVIEWS);
  }
}
