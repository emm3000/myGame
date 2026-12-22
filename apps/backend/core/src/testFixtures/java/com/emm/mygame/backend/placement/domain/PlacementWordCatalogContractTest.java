package com.emm.mygame.backend.placement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class PlacementWordCatalogContractTest {

  private static final PlacementWord SCHOOL =
      new PlacementWord("word-1", "school", "School", "escuela", "where children learn", false);
  private static final PlacementWord CHILD =
      new PlacementWord("word-2", "child", "child", "niño", "a young person", true);
  private static final PlacementWord KITCHEN =
      new PlacementWord("word-3", "kitchen", "kitchen", "cocina", "where you cook", false);

  protected abstract void add(Band band, PlacementWord word);

  protected abstract PlacementWordCatalog placementWords();

  @BeforeEach
  void add_two_words_of_band_1_and_one_of_band_2() {
    add(Band.ONE, SCHOOL);
    add(Band.TWO, KITCHEN);
    add(Band.ONE, CHILD);
  }

  @Test
  void a_band_answers_its_own_words_whole_in_the_order_they_were_added() {
    assertThat(placementWords().findPlacementWords(Band.ONE)).containsExactly(SCHOOL, CHILD);
  }

  @Test
  void a_band_with_no_word_answers_none() {
    assertThat(placementWords().findPlacementWords(Band.THREE)).isEmpty();
  }
}
