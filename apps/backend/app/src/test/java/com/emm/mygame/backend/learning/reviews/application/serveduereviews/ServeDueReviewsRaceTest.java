package com.emm.mygame.backend.learning.reviews.application.serveduereviews;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
class ServeDueReviewsRaceTest extends SharedPostgres {

  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);
  private static final Instant LONG_AGO = Instant.parse("2026-11-10T09:00:00Z");
  private static final HeldCard GLASS_THAT_OPENS_LESSON_THREE =
      new HeldCard("word-32", new EnteredCard(Instant.parse("2099-01-01T00:00:00Z")));

  private final ServeDueReviews serveDueReviews;
  private final CardRepository cards;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  ServeDueReviewsRaceTest(
      ServeDueReviews serveDueReviews,
      CardRepository cards,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.serveDueReviews = serveDueReviews;
    this.cards = cards;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void give_ana_two_due_words() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    var recalled = new RecalledMemory(1, 5, LONG_AGO, MemoryRating.GOOD);
    cards.saveAll(
        AccountRows.ANA,
        List.of(
            new HeldCard("lesson-1-1", new EnteredCard(LONG_AGO)),
            new HeldCard("lesson-2-1", new CardInReview(LONG_AGO, recalled, false))));
  }

  @Test
  void of_two_reads_at_once_the_second_shows_the_frames_the_first_kept() {
    var first = new AtomicReference<DueReviews>();

    Race<DueReviews> race =
        race(
            transactions,
            jdbc,
            () -> {
              first.set(serve());
              cards.saveAll(AccountRows.ANA, List.of(GLASS_THAT_OPENS_LESSON_THREE));
            },
            () -> CompletableFuture.supplyAsync(this::serve));

    assertThat(race.second())
        .succeedsWithin(SECOND_ENDS_WITHIN)
        .satisfies(second -> assertThat(second.due()).hasSize(2).isEqualTo(first.get().due()));
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(wordsWithAPendingReview()).containsExactlyInAnyOrder("lesson-1-1", "lesson-2-1");
  }

  private List<String> wordsWithAPendingReview() {
    return jdbc.sql("select word_id from pending_reviews").query(String.class).list();
  }

  private DueReviews serve() {
    return serveDueReviews.execute(new ServeDueReviewsCommand(AccountRows.ANA));
  }
}
