package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class BandCatalogContractTest {

  protected abstract void listWord(Band band, String headword);

  protected abstract void teach(Band band, String headword);

  protected abstract BandCatalog bandCatalog();

  @BeforeEach
  void list_two_words_of_band_1_and_one_of_band_2() {
    listWord(Band.ONE, "school");
    listWord(Band.ONE, "child");
    listWord(Band.TWO, "kitchen");
  }

  @Test
  void a_band_answers_its_own_words_in_the_order_they_are_listed() {
    assertThat(bandCatalog().wordsOfBand(Band.ONE))
        .containsExactly(new BandWord("school"), new BandWord("child"));
  }

  @Test
  void a_band_that_lists_no_word_answers_none() {
    assertThat(bandCatalog().wordsOfBand(Band.THREE)).isEmpty();
  }

  @Test
  void a_band_has_lessons_once_one_teaches_it() {
    teach(Band.TWO, "kitchen");

    assertThat(bandCatalog().hasLessons(Band.TWO)).isTrue();
  }

  @Test
  void a_band_no_lesson_teaches_has_none() {
    teach(Band.TWO, "kitchen");

    assertThat(bandCatalog().hasLessons(Band.ONE)).isFalse();
  }
}
