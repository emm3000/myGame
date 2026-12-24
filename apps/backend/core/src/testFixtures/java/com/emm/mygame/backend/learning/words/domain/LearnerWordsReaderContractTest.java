package com.emm.mygame.backend.learning.words.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

public abstract class LearnerWordsReaderContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final int REVIEWS_PER_WORD = 6;

  private static final Instant ENTERED_AT = Instant.parse("2026-12-16T09:00:00.123Z");
  private static final HeldCard SCHOOL = new HeldCard("school", new EnteredCard(ENTERED_AT));
  private static final HeldCard WORK = new HeldCard("work", new EnteredCard(ENTERED_AT));

  protected abstract LearnerWordsReader words();

  protected abstract void register(PlayerId playerId, Scaffold scaffold);

  protected abstract void hold(PlayerId playerId, List<HeldCard> cards);

  protected abstract void log(PlayerId playerId, String wordId, List<LoggedRating> reviews);

  @Test
  void answers_no_words_for_a_player_with_no_account() {
    assertThat(words().find(ANA, REVIEWS_PER_WORD)).isEmpty();
  }

  @Test
  void answers_the_scaffold_of_a_player_with_no_card() {
    register(ANA, Scaffold.NONE);

    assertThat(words().find(ANA, REVIEWS_PER_WORD))
        .contains(new StoredLearnerWords(Scaffold.NONE, List.of()));
  }

  @Test
  void answers_each_card_as_it_is_held() {
    var memory =
        new RecalledMemory(46.3169, 2.0975, ENTERED_AT.plusSeconds(600), MemoryRating.GOOD);
    var reviewed = new HeldCard("food", new CardInReview(ENTERED_AT, memory, true));
    register(ANA, Scaffold.ES);
    hold(ANA, List.of(reviewed, SCHOOL));

    assertThat(cardsOf(ANA)).extracting(CardWithReviews::held).containsExactly(reviewed, SCHOOL);
  }

  @Test
  void answers_the_cards_with_every_capital_before_a_small_letter() {
    var smallLetter = new HeldCard("april", new EnteredCard(ENTERED_AT));
    var capital = new HeldCard("Monday", new EnteredCard(ENTERED_AT));
    register(ANA, Scaffold.ES);
    hold(ANA, List.of(smallLetter, capital));

    assertThat(cardsOf(ANA))
        .extracting(CardWithReviews::held)
        .containsExactly(capital, smallLetter);
  }

  @Test
  void answers_a_card_never_reviewed_with_no_review() {
    register(ANA, Scaffold.ES);
    hold(ANA, List.of(SCHOOL, WORK));
    log(ANA, "work", List.of(review(MemoryRating.GOOD, 1)));

    assertThat(cardsOf(ANA).getFirst()).isEqualTo(new CardWithReviews(SCHOOL, List.of()));
  }

  @Test
  void answers_the_reviews_of_a_word_the_latest_first() {
    LoggedRating first = review(MemoryRating.GOOD, 1);
    LoggedRating second = review(MemoryRating.HARD, 2);
    LoggedRating third = review(MemoryRating.AGAIN, 3);
    register(ANA, Scaffold.ES);
    hold(ANA, List.of(SCHOOL));
    log(ANA, "school", List.of(second, third, first));

    assertThat(cardsOf(ANA))
        .containsExactly(new CardWithReviews(SCHOOL, List.of(third, second, first)));
  }

  @Test
  void answers_the_later_logged_of_two_reviews_of_one_instant_first() {
    LoggedRating loggedFirst = review(MemoryRating.AGAIN, 1);
    LoggedRating loggedSecond = review(MemoryRating.GOOD, 1);
    register(ANA, Scaffold.ES);
    hold(ANA, List.of(SCHOOL));
    log(ANA, "school", List.of(loggedFirst, loggedSecond));

    assertThat(cardsOf(ANA))
        .containsExactly(new CardWithReviews(SCHOOL, List.of(loggedSecond, loggedFirst)));
  }

  @Test
  void answers_the_last_reviews_of_each_word_up_to_the_limit() {
    List<LoggedRating> schoolReviews =
        Stream.of(1, 2, 3, 4, 5, 6, 7, 8).map(day -> review(MemoryRating.GOOD, day)).toList();
    List<LoggedRating> workReviews =
        List.of(review(MemoryRating.GOOD, 9), review(MemoryRating.AGAIN, 10));
    register(ANA, Scaffold.ES);
    hold(ANA, List.of(SCHOOL, WORK));
    log(ANA, "school", schoolReviews);
    log(ANA, "work", workReviews);

    assertThat(cardsOf(ANA))
        .containsExactly(
            new CardWithReviews(SCHOOL, schoolReviews.subList(2, 8).reversed()),
            new CardWithReviews(WORK, workReviews.reversed()));
  }

  @Test
  void leaves_out_the_cards_of_another_player() {
    register(ANA, Scaffold.ES);
    register(BRUNO, Scaffold.ES);
    hold(ANA, List.of(WORK));
    hold(BRUNO, List.of(SCHOOL));

    assertThat(cardsOf(BRUNO)).extracting(CardWithReviews::held).containsExactly(SCHOOL);
  }

  @Test
  void leaves_out_the_reviews_of_another_player() {
    LoggedRating brunosReview = review(MemoryRating.GOOD, 1);
    register(ANA, Scaffold.ES);
    register(BRUNO, Scaffold.ES);
    hold(ANA, List.of(SCHOOL));
    hold(BRUNO, List.of(SCHOOL));
    log(ANA, "school", List.of(review(MemoryRating.AGAIN, 2)));
    log(BRUNO, "school", List.of(brunosReview));

    assertThat(cardsOf(BRUNO).getFirst().latestReviews()).containsExactly(brunosReview);
  }

  private List<CardWithReviews> cardsOf(PlayerId playerId) {
    return words().find(playerId, REVIEWS_PER_WORD).orElseThrow().cards();
  }

  private static LoggedRating review(MemoryRating rating, int daysAfterEntry) {
    return new LoggedRating(rating, ENTERED_AT.plus(Duration.ofDays(daysAfterEntry)));
  }
}
