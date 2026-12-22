package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class PendingReviewRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final String SCHOOL_FRAME = "I walk to ____ every day.";

  private static final PendingReview HINTED = new PendingReview(true, null, null, null);
  private static final PendingReview SHOWN = new PendingReview(false, SCHOOL_FRAME, null, null);
  private static final PendingReview SHOWN_FOOD =
      new PendingReview(false, "We buy ____ for the week.", null, null);
  private static final PendingReview MISSED_AND_TYPED =
      new PendingReview(true, SCHOOL_FRAME, "scool", "i  walk to the school, every day ");

  protected abstract PendingReviewRepository pendingReviews();

  @Test
  void answers_no_pending_review_for_a_player_who_waits_on_none() {
    assertThat(pendingReviews().findPendingReviews(ANA)).isEmpty();
  }

  @Test
  void finds_no_pending_review_of_a_word_that_waits_on_nothing() {
    save("school", HINTED);

    assertThat(pendingReviews().find(ANA, "food")).isEmpty();
  }

  @Test
  void finds_a_pending_review_exactly_as_it_was_saved() {
    save("school", MISSED_AND_TYPED);

    assertThat(pendingReviews().find(ANA, "school"))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(MISSED_AND_TYPED);
  }

  @Test
  void finds_a_fresh_pending_review_with_nothing_in_it() {
    save("school", PendingReview.fresh());

    assertThat(pendingReviews().find(ANA, "school"))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(new PendingReview(false, null, null, null));
  }

  @Test
  void answers_every_pending_review_of_one_save_by_its_word() {
    Map<String, PendingReview> saved = Map.of("school", MISSED_AND_TYPED, "food", SHOWN_FOOD);

    pendingReviews().saveAll(ANA, saved);

    assertThatAnaWaitsOn(saved);
  }

  @Test
  void stores_nothing_for_a_save_of_none() {
    pendingReviews().saveAll(ANA, Map.of());

    assertThat(pendingReviews().findPendingReviews(ANA)).isEmpty();
  }

  @Test
  void keeps_the_first_frame_when_a_later_save_names_another() {
    save("school", SHOWN);

    save("school", new PendingReview(false, "My ____ is new.", null, null));

    assertThatAnaWaitsOn(Map.of("school", SHOWN));
  }

  @Test
  void keeps_the_first_frame_when_a_later_save_names_none() {
    save("school", SHOWN);

    save("school", PendingReview.fresh());

    assertThatAnaWaitsOn(Map.of("school", SHOWN));
  }

  @Test
  void stores_the_frame_of_a_later_save_when_none_was_shown() {
    save("school", HINTED);

    save("school", SHOWN);

    assertThatAnaWaitsOn(Map.of("school", SHOWN));
  }

  @Test
  void replaces_everything_but_the_frame() {
    save("school", MISSED_AND_TYPED);

    save("school", new PendingReview(false, SCHOOL_FRAME, "shcool", "I walk to school."));

    assertThatAnaWaitsOn(
        Map.of("school", new PendingReview(false, SCHOOL_FRAME, "shcool", "I walk to school.")));
  }

  @Test
  void clears_the_answers_a_later_save_lacks() {
    save("school", MISSED_AND_TYPED);

    save("school", SHOWN);

    assertThatAnaWaitsOn(Map.of("school", SHOWN));
  }

  @Test
  void forgets_a_deleted_pending_review_alone() {
    pendingReviews().saveAll(ANA, Map.of("school", SHOWN, "food", SHOWN_FOOD));

    pendingReviews().delete(ANA, "school");

    assertThatAnaWaitsOn(Map.of("food", SHOWN_FOOD));
  }

  @Test
  void keeps_what_waits_when_the_deleted_word_waits_on_nothing() {
    save("food", SHOWN_FOOD);

    pendingReviews().delete(ANA, "school");

    assertThatAnaWaitsOn(Map.of("food", SHOWN_FOOD));
  }

  @Test
  void keeps_one_pending_review_of_a_word_for_each_player() {
    save("school", MISSED_AND_TYPED);

    pendingReviews().saveAll(BRUNO, Map.of("school", SHOWN));

    assertThatAnaWaitsOn(Map.of("school", MISSED_AND_TYPED));
    assertThat(pendingReviews().find(BRUNO, "school"))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(SHOWN);
  }

  @Test
  void keeps_the_pending_review_another_player_has_of_a_deleted_word() {
    save("school", SHOWN);
    pendingReviews().saveAll(BRUNO, Map.of("school", HINTED));

    pendingReviews().delete(BRUNO, "school");

    assertThatAnaWaitsOn(Map.of("school", SHOWN));
  }

  private void save(String wordId, PendingReview pendingReview) {
    pendingReviews().saveAll(ANA, Map.of(wordId, pendingReview));
  }

  private void assertThatAnaWaitsOn(Map<String, PendingReview> expected) {
    assertThat(pendingReviews().findPendingReviews(ANA))
        .usingRecursiveComparison()
        .isEqualTo(expected);
  }
}
