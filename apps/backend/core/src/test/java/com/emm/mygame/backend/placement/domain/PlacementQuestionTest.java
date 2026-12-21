package com.emm.mygame.backend.placement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlacementQuestionTest {

  @Test
  void keeps_its_choices_when_the_callers_list_changes() {
    var asked = new PlacementWord("word-1", "home", "home", "casa", "where you live", false);
    var choice = new PlacementChoice("38d08d90", asked);
    List<PlacementChoice> callersChoices = new ArrayList<>(List.of(choice));
    var question = new PlacementQuestion(asked, callersChoices);

    callersChoices.clear();

    assertThat(question.choices()).containsExactly(choice);
  }
}
