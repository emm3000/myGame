package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import org.junit.jupiter.api.Test;

public abstract class FrameCatalogContractTest {

  protected abstract FrameCatalog recordedFrames();

  @Test
  void a_frame_links_its_card_words() {
    assertThat(recordedFrames().findTokensOrWholeFrame("word-61", "We leave after dinner."))
        .containsExactly(
            new PlainText("We "),
            new LinkedText("leave", "word-61"),
            new PlainText(" after "),
            new LinkedText("dinner", "word-38"),
            new PlainText("."));
  }

  @Test
  void a_gapped_frame_links_its_card_words_and_not_its_gap() {
    assertThat(recordedFrames().findTokensOrWholeFrame("word-61", "We ____ after dinner."))
        .containsExactly(
            new PlainText("We ____ after "),
            new LinkedText("dinner", "word-38"),
            new PlainText("."));
  }

  @Test
  void a_frame_of_another_word_is_one_plain_text() {
    assertThat(recordedFrames().findTokensOrWholeFrame("word-38", "We leave after dinner."))
        .containsExactly(new PlainText("We leave after dinner."));
  }

  @Test
  void a_frame_of_a_word_no_lesson_teaches_is_one_plain_text() {
    assertThat(recordedFrames().findTokensOrWholeFrame("word-5", "This is my house."))
        .containsExactly(new PlainText("This is my house."));
  }

  @Test
  void a_verb_gives_its_irregular_forms_with_its_regular_ones() {
    assertThat(recordedFrames().findAnswerForms("word-61"))
        .containsExactlyInAnyOrder("leave", "leaves", "left", "leaved", "leaving", "leavings");
  }

  @Test
  void the_answer_forms_a_caller_reads_cannot_be_changed() {
    Set<String> answerForms = recordedFrames().findAnswerForms("word-61");

    assertThatThrownBy(() -> answerForms.add("depart"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void a_word_no_lesson_teaches_gives_no_answer_form() {
    assertThat(recordedFrames().findAnswerForms("word-5")).isEmpty();
  }
}
