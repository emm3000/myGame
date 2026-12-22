package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

public abstract class TextCatalogContractTest {

  protected abstract TextCatalog recordedTexts();

  @Test
  void the_texts_come_whole_in_the_order_of_the_file() {
    assertThat(recordedTexts().texts())
        .containsExactly(
            new Text("text-1", "lesson-1", "Home", List.of("This is my home.")),
            new Text(
                "text-2",
                "lesson-3",
                "After Dinner",
                List.of(
                    "My neighbor left after dinner.",
                    "Her gift was a glass plate.",
                    "It's in my kitchen.")));
  }

  @Test
  void a_sentence_links_its_card_words() {
    assertThat(recordedTexts().findTokensOrWholeSentence("text-1", "This is my home."))
        .containsExactly(
            new PlainText("This is my "), new LinkedText("home", "lesson-1-1"), new PlainText("."));
  }

  @Test
  void a_sentence_of_another_text_is_one_plain_text() {
    assertThat(recordedTexts().findTokensOrWholeSentence("text-2", "This is my home."))
        .containsExactly(new PlainText("This is my home."));
  }

  @Test
  void a_sentence_of_a_text_the_content_lacks_is_one_plain_text() {
    assertThat(recordedTexts().findTokensOrWholeSentence("text-9", "This is my home."))
        .containsExactly(new PlainText("This is my home."));
  }
}
