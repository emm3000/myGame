package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BandProgressCounterTest {

  private static final Instant STARTED_AT = Instant.parse("2026-11-12T09:00:00Z");
  private static final List<BandStart> BAND_ONE_STARTED =
      List.of(new BandStart(Band.ONE, STARTED_AT));

  private final InMemoryLessonCatalog lessonCatalog = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bandCatalog = new InMemoryBandCatalog();
  private final BandProgressCounter counter = new BandProgressCounter(lessonCatalog, bandCatalog);

  @Test
  void counts_the_words_held_of_a_started_band() {
    lessonCatalog.addLesson(DraftedLesson.of("lesson-17", "say", "make", "take"));
    listWords(Band.ONE, "say", "make", "take");

    assertThat(
            counter.countHeldWords(BAND_ONE_STARTED, cardsFor("lesson-17-say", "lesson-17-make")))
        .containsExactly(new BandProgress(Band.ONE, 2, 3));
  }

  @Test
  void leaves_a_chrome_word_out_of_the_count() {
    lessonCatalog.addLesson(DraftedLesson.of("lesson-1", "home"));
    lessonCatalog.addLesson(DraftedLesson.of("lesson-17", "say", "make"));
    listWords(Band.ONE, "say", "make");
    bandCatalog.listChromeWord(Band.ONE, "home");

    assertThat(counter.countHeldWords(BAND_ONE_STARTED, cardsFor("lesson-1-home", "lesson-17-say")))
        .extracting(BandProgress::count)
        .containsExactly(1);
  }

  @Test
  void leaves_a_chrome_word_out_of_the_total() {
    listWords(Band.ONE, "say", "make");
    bandCatalog.listChromeWord(Band.ONE, "home");

    assertThat(counter.countHeldWords(BAND_ONE_STARTED, List.of()))
        .extracting(BandProgress::total)
        .containsExactly(2);
  }

  @Test
  void counts_two_cards_of_one_headword_once() {
    lessonCatalog.addLesson(DraftedLesson.of("lesson-17", "say"));
    lessonCatalog.addLesson(DraftedLesson.of("lesson-18", "say"));
    listWords(Band.ONE, "say", "make");

    assertThat(counter.countHeldWords(BAND_ONE_STARTED, cardsFor("lesson-17-say", "lesson-18-say")))
        .containsExactly(new BandProgress(Band.ONE, 1, 2));
  }

  @Test
  void counts_a_word_taught_with_a_capital_letter() {
    lessonCatalog.addLesson(DraftedLesson.of("lesson-17", "English"));
    listWords(Band.ONE, "english");

    assertThat(counter.countHeldWords(BAND_ONE_STARTED, cardsFor("lesson-17-English")))
        .containsExactly(new BandProgress(Band.ONE, 1, 1));
  }

  @Test
  void passes_over_a_card_whose_word_no_lesson_teaches() {
    listWords(Band.ONE, "say");

    assertThat(counter.countHeldWords(BAND_ONE_STARTED, cardsFor("lesson-99-say")))
        .containsExactly(new BandProgress(Band.ONE, 0, 1));
  }

  @Test
  void answers_no_line_for_a_band_not_started() {
    lessonCatalog.addLesson(DraftedLesson.of("lesson-40", "difficulty"));
    listWords(Band.ONE, "say");
    listWords(Band.TWO, "difficulty");

    assertThat(counter.countHeldWords(BAND_ONE_STARTED, cardsFor("lesson-40-difficulty")))
        .containsExactly(new BandProgress(Band.ONE, 0, 1));
  }

  @Test
  void answers_no_line_for_a_learner_who_started_no_band() {
    lessonCatalog.addLesson(DraftedLesson.of("lesson-17", "say"));
    listWords(Band.ONE, "say");

    assertThat(counter.countHeldWords(List.of(), cardsFor("lesson-17-say"))).isEmpty();
  }

  private void listWords(Band band, String... headwords) {
    Stream.of(headwords).forEach(headword -> bandCatalog.listWord(band, headword));
  }

  private static List<HeldCard> cardsFor(String... wordIds) {
    return Stream.of(wordIds)
        .map(wordId -> new HeldCard(wordId, new EnteredCard(STARTED_AT)))
        .toList();
  }
}
