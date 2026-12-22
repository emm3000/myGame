package com.emm.mygame.backend.learning.words.domain;

import static com.emm.mygame.backend.learning.memory.domain.MemoryRating.AGAIN;
import static com.emm.mygame.backend.learning.memory.domain.MemoryRating.GOOD;
import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class WordsToWorkOnTest {

  private static final Instant FIRST_DAY = Instant.parse("2026-12-16T09:00:00Z");
  private static final Instant SECOND_DAY = FIRST_DAY.plus(Duration.ofDays(1));
  private static final WordsToWorkOnTerms TERMS = new WordsToWorkOnTerms(2, 6, 10);
  private static final Set<String> NONE_KEPT = Set.of();

  @Test
  void a_word_missed_twice_is_to_work_on() {
    CardWithReviews missedTwice = missedTwice("school", FIRST_DAY);

    assertThat(choose(missedTwice).shown())
        .containsExactly(
            new WordToWorkOn("school", 2, 5, missedTwice.latestReviews().getFirst().reviewedAt()));
  }

  @Test
  void a_word_missed_once_is_not_to_work_on() {
    CardWithReviews missedOnce = ReviewedCard.atEachDue("work", FIRST_DAY, GOOD, GOOD, AGAIN);

    assertThat(choose(missedOnce).shown()).isEmpty();
  }

  @Test
  void a_miss_seven_reviews_ago_does_not_count() {
    assertThat(chooseFromReader(AGAIN, AGAIN, GOOD, GOOD, GOOD, GOOD, GOOD).shown()).isEmpty();
  }

  @Test
  void a_miss_six_reviews_ago_counts() {
    assertThat(chooseFromReader(GOOD, AGAIN, AGAIN, GOOD, GOOD, GOOD, GOOD).shown())
        .extracting(WordToWorkOn::missCount)
        .containsExactly(2);
  }

  @Test
  void more_misses_come_before_more_recent_ones() {
    CardWithReviews missedLater = missedTwice("food", SECOND_DAY);
    CardWithReviews missedMore =
        ReviewedCard.atEachDue("work", FIRST_DAY, GOOD, GOOD, AGAIN, GOOD, AGAIN, AGAIN);

    assertThat(shownWordIds(choose(missedLater, missedMore))).containsExactly("work", "food");
  }

  @Test
  void of_words_missed_as_often_the_latest_miss_comes_first() {
    CardWithReviews missedEarlier = missedTwice("food", FIRST_DAY);
    CardWithReviews missedLater = missedTwice("work", SECOND_DAY);

    assertThat(shownWordIds(choose(missedEarlier, missedLater))).containsExactly("work", "food");
  }

  @Test
  void words_missed_as_often_at_one_instant_are_ordered_by_word_id() {
    assertThat(
            shownWordIds(
                choose(
                    missedTwice("work", FIRST_DAY),
                    missedTwice("school", FIRST_DAY),
                    missedTwice("food", FIRST_DAY))))
        .containsExactly("food", "school", "work");
  }

  @Test
  void ten_words_are_shown_after_the_kept_ones_leave() {
    List<String> wordIds = IntStream.range(10, 23).mapToObj(number -> "word-" + number).toList();
    List<CardWithReviews> cards =
        wordIds.stream().map(wordId -> missedTwice(wordId, FIRST_DAY)).toList();

    WordsToWorkOn toWorkOn = WordsToWorkOn.choose(cards, Set.of("word-10", "word-11"), TERMS);

    assertThat(shownWordIds(toWorkOn)).isEqualTo(wordIds.subList(2, 12));
  }

  @Test
  void a_kept_word_past_the_ten_shown_is_counted() {
    List<CardWithReviews> cards =
        IntStream.range(10, 23)
            .mapToObj(number -> missedTwice("word-" + number, FIRST_DAY))
            .toList();

    WordsToWorkOn toWorkOn = WordsToWorkOn.choose(cards, Set.of("word-10", "word-22"), TERMS);

    assertThat(toWorkOn.keptCount()).isEqualTo(2);
  }

  @Test
  void a_kept_word_missed_once_is_not_counted() {
    List<CardWithReviews> cards =
        List.of(
            missedTwice("school", FIRST_DAY),
            ReviewedCard.atEachDue("work", FIRST_DAY, GOOD, GOOD, AGAIN));

    assertThat(WordsToWorkOn.choose(cards, Set.of("school", "work"), TERMS).keptCount())
        .isEqualTo(1);
  }

  private static WordsToWorkOn choose(CardWithReviews... cards) {
    return WordsToWorkOn.choose(List.of(cards), NONE_KEPT, TERMS);
  }

  private static WordsToWorkOn chooseFromReader(MemoryRating... ratingsFromTheFirst) {
    var learner = new PlayerId(new UUID(0, 1));
    var reader = new InMemoryLearnerWordsReader();
    reader.register(learner, Scaffold.ES);
    reader.hold(learner, List.of(new HeldCard("school", new EnteredCard(FIRST_DAY))));
    reader.log(learner, "school", oneADay(ratingsFromTheFirst));
    StoredLearnerWords stored = reader.find(learner, TERMS.lastReviews()).orElseThrow();
    return WordsToWorkOn.choose(stored.cards(), NONE_KEPT, TERMS);
  }

  private static List<LoggedRating> oneADay(MemoryRating... ratings) {
    List<LoggedRating> reviews = new ArrayList<>();
    for (MemoryRating rating : ratings) {
      reviews.add(new LoggedRating(rating, FIRST_DAY.plus(Duration.ofDays(reviews.size()))));
    }
    return reviews;
  }

  private static CardWithReviews missedTwice(String wordId, Instant enteredAt) {
    return ReviewedCard.atEachDue(wordId, enteredAt, GOOD, GOOD, AGAIN, GOOD, AGAIN);
  }

  private static List<String> shownWordIds(WordsToWorkOn toWorkOn) {
    return toWorkOn.shown().stream().map(WordToWorkOn::wordId).toList();
  }
}
