package com.emm.mygame.backend.platform.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public abstract class RandomSourceContractTest {

  protected static final List<String> HEADWORDS =
      List.of("say", "make", "know", "time", "year", "think", "see", "come", "want", "look");

  protected abstract RandomSource random();

  @Test
  void a_sample_holds_the_count_asked() {
    assertThat(random().sampleOf(new ArrayList<>(HEADWORDS), 3)).hasSize(3);
  }

  @Test
  void a_sample_holds_no_item_twice() {
    assertThat(random().sampleOf(new ArrayList<>(HEADWORDS), HEADWORDS.size()))
        .containsExactlyInAnyOrderElementsOf(HEADWORDS);
  }

  @Test
  void a_sample_of_more_items_than_there_are_is_refused() {
    assertThatThrownBy(() -> random().sampleOf(new ArrayList<>(HEADWORDS), 11))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Cannot sample 11 of 10 items");
  }

  @Test
  void the_list_sampled_is_left_as_it_was() {
    List<String> items = new ArrayList<>(HEADWORDS);

    random().sampleOf(items, 5);

    assertThat(items).isEqualTo(HEADWORDS);
  }
}
