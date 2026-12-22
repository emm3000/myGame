package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewCalendarTest {

  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final ReviewCalendar CALENDAR = new ReviewCalendar(MemoryTerms.DEFAULT);

  @Test
  void a_card_is_due_at_its_due_instant() {
    assertThat(dueWordsAt(NOW, dueAt("home", NOW))).containsExactly("home");
  }

  @Test
  void a_card_is_not_due_one_millisecond_before_its_due_instant() {
    assertThat(dueWordsAt(NOW.minusMillis(1), dueAt("home", NOW))).isEmpty();
  }

  @Test
  void the_card_due_the_longest_comes_first() {
    assertThat(dueWordsAt(NOW, dueAt("food", NOW), dueAt("work", NOW.minusSeconds(60))))
        .containsExactly("work", "food");
  }

  @Test
  void cards_due_at_one_instant_are_ordered_by_word_id() {
    assertThat(dueWordsAt(NOW, dueAt("work", NOW), dueAt("food", NOW), dueAt("school", NOW)))
        .containsExactly("food", "school", "work");
  }

  @Test
  void a_due_card_carries_the_instant_its_step_ends() {
    var memory = new RecalledMemory(2.5, 5, NOW.minusSeconds(90), MemoryRating.AGAIN);
    var onFirstStep =
        new HeldCard(
            "home", new CardOnStep(NOW.minusSeconds(120), StepPhase.LEARNING, 0, memory, false));

    assertThat(CALENDAR.dueCardsAt(List.of(onFirstStep), NOW).inDueOrder())
        .containsExactly(new DueCard(onFirstStep, NOW.minusSeconds(30)));
  }

  @Test
  void a_card_due_now_is_not_the_next_one_due() {
    assertThat(CALENDAR.nextDueAfter(List.of(dueAt("home", NOW)), NOW)).isEmpty();
  }

  @Test
  void a_card_due_one_millisecond_from_now_is_the_next_one_due() {
    assertThat(CALENDAR.nextDueAfter(List.of(dueAt("home", NOW.plusMillis(1))), NOW))
        .contains(NOW.plusMillis(1));
  }

  @Test
  void the_next_due_instant_is_the_earliest_of_the_later_ones() {
    List<HeldCard> cards =
        List.of(
            dueAt("food", NOW.plusSeconds(600)),
            dueAt("home", NOW.plusSeconds(60)),
            dueAt("work", NOW.minusSeconds(60)));

    assertThat(CALENDAR.nextDueAfter(cards, NOW)).contains(NOW.plusSeconds(60));
  }

  private static List<String> dueWordsAt(Instant now, HeldCard... cards) {
    return CALENDAR.dueCardsAt(List.of(cards), now).inDueOrder().stream()
        .map(due -> due.held().wordId())
        .toList();
  }

  private static HeldCard dueAt(String wordId, Instant dueAt) {
    return new HeldCard(wordId, new EnteredCard(dueAt));
  }
}
