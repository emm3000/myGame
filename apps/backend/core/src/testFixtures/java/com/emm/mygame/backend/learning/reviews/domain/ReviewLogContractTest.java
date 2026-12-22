package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class ReviewLogContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Instant REVIEWED_AT = Instant.parse("2026-11-23T09:10:00.456Z");

  protected abstract ReviewLog reviewLog();

  protected abstract List<String> findLoggedAnswers(PlayerId playerId);

  @Test
  void keeps_two_reviews_of_one_instant_in_the_order_they_were_appended() {
    reviewLog().append(recallOf(ANA, "zoo"));
    reviewLog().append(recallOf(ANA, "airport"));

    assertThat(findLoggedAnswers(ANA)).containsExactly("zoo", "airport");
  }

  @Test
  void keeps_an_earlier_review_equal_to_the_next_one() {
    reviewLog().append(recallOf(ANA, "school"));
    reviewLog().append(recallOf(ANA, "school"));

    assertThat(findLoggedAnswers(ANA)).containsExactly("school", "school");
  }

  @Test
  void keeps_the_log_of_one_player_from_another() {
    reviewLog().append(recallOf(ANA, "school"));
    reviewLog().append(recallOf(BRUNO, "food"));

    assertThat(findLoggedAnswers(BRUNO)).containsExactly("food");
  }

  private static ReviewLogEntry recallOf(PlayerId playerId, String answer) {
    Instant enteredAt = Instant.parse("2026-11-10T09:00:00.123Z");
    Instant lastReviewAt = Instant.parse("2026-11-20T09:10:00.456Z");
    var before = new RecalledMemory(3.5, 2.1043, lastReviewAt, MemoryRating.GOOD);
    var after = new RecalledMemory(9.25, 2.0975, REVIEWED_AT, MemoryRating.GOOD);
    return new ReviewLogEntry(
        playerId,
        "school",
        REVIEWED_AT,
        new LoggedAnswer(answer, null, false, null, null),
        MemoryRating.GOOD,
        new CardInReview(enteredAt, before, false),
        new CardInReview(enteredAt, after, false));
  }
}
