package com.emm.mygame.backend.content.infrastructure.json.frames;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.content.infrastructure.json.LessonFolder;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalogContractTest;
import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FrameCatalogAdapterTest {

  private LessonFolder folder;

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @Test
  void a_word_at_the_end_of_its_frame_is_linked_by_its_place_alone() throws IOException {
    folder.replace("words.json", "Come home for dinner\"", "Come home for zyx\"");

    assertThat(tokensOf("word-38", "Come home for zyx"))
        .containsExactly(
            new PlainText("Come "),
            new LinkedText("home", "lesson-1-1"),
            new PlainText(" for "),
            new LinkedText("zyx", "word-38"));
  }

  @Test
  void each_word_of_a_unit_links_to_the_unit() throws IOException {
    assertThat(tokensOf("word-62", "Can you clean up the kitchen?"))
        .containsExactly(
            new PlainText("Can you "),
            new LinkedText("clean", "word-62"),
            new PlainText(" "),
            new LinkedText("up", "word-62"),
            new PlainText(" the "),
            new LinkedText("kitchen", "lesson-2-1"),
            new PlainText("?"));
  }

  @Test
  void a_word_in_the_gap_links_to_the_card_of_the_frame_and_not_to_its_own() throws IOException {
    folder.replace("words.json", "We leave after dinner.", "We dinner after dinner.");

    assertThat(tokensOf("word-61", "We dinner after dinner."))
        .containsExactly(
            new PlainText("We "),
            new LinkedText("dinner", "word-61"),
            new PlainText(" after "),
            new LinkedText("dinner", "word-38"),
            new PlainText("."));
  }

  @Test
  void a_lemma_with_a_capital_is_linked() throws IOException {
    folder.replace("words.json", "\"lemma\": \"dinner\"", "\"lemma\": \"Dinner\"");

    assertThat(tokensOf("word-61", "We ____ after dinner."))
        .containsExactly(
            new PlainText("We ____ after "),
            new LinkedText("dinner", "word-38"),
            new PlainText("."));
  }

  @Test
  void a_word_after_a_blank_shorter_than_its_answer_links_by_its_form() throws IOException {
    folder.replace("words.json", "Dinner is in the kitchen.", "The kitchen home.");
    folder.replace("words.json", "Dinner is in the ____.", "The ____ home.");

    assertThat(tokensOf("lesson-2-1", "The ____ home."))
        .containsExactly(
            new PlainText("The ____ "), new LinkedText("home", "lesson-1-1"), new PlainText("."));
  }

  @Test
  void a_headword_two_cards_teach_links_to_neither() throws IOException {
    folder.replace("words.json", "\"lemma\": \"glass\"", "\"lemma\": \"dinner\"");

    assertThat(tokensOf("word-61", "We ____ after dinner."))
        .containsExactly(new PlainText("We ____ after dinner."));
  }

  @Test
  void a_word_two_lessons_teach_is_not_linked_outside_its_gap() throws IOException {
    folder.replace("lesson-4.json", "\"word-62\"", "\"word-62\", \"word-38\"");

    assertThat(tokensOf("word-61", "We ____ after dinner."))
        .containsExactly(new PlainText("We ____ after dinner."));
  }

  @Test
  void a_word_its_frame_names_in_no_card_sense_is_not_linked() throws IOException {
    assertThat(tokensOf("word-60", "It's a glass ____."))
        .containsExactly(new PlainText("It's a glass ____."));
  }

  @Test
  void a_capital_does_not_link_a_word_named_in_no_card_sense() throws IOException {
    folder.replace("words.json", "It's a glass ____.", "It's a Glass ____.");

    assertThat(tokensOf("word-60", "It's a Glass ____."))
        .containsExactly(new PlainText("It's a Glass ____."));
  }

  @Test
  void a_homograph_links_to_the_card_the_lexicon_names() throws IOException {
    assertThat(tokensOf("word-48", "She left with a ____."))
        .containsExactly(
            new PlainText("She "),
            new LinkedText("left", "word-61"),
            new PlainText(" with a ____."));
  }

  @Test
  void a_frame_that_starts_with_a_card_word_starts_with_its_link() throws IOException {
    assertThat(tokensOf("lesson-2-1", "Dinner is in the ____."))
        .containsExactly(new LinkedText("Dinner", "word-38"), new PlainText(" is in the ____."));
  }

  @Test
  void a_digit_ends_a_word() throws IOException {
    folder.replace("words.json", "We ____ after dinner.", "We ____ after dinner2.");

    assertThat(tokensOf("word-61", "We ____ after dinner2."))
        .containsExactly(
            new PlainText("We ____ after "),
            new LinkedText("dinner", "word-38"),
            new PlainText("2."));
  }

  @ParameterizedTest
  @ValueSource(strings = {"'s", "-time"})
  void an_apostrophe_or_a_hyphen_ends_a_word(String ending) throws IOException {
    folder.replace("words.json", "We ____ after dinner.", "We ____ after dinner" + ending);

    assertThat(tokensOf("word-61", "We ____ after dinner" + ending))
        .containsExactly(
            new PlainText("We ____ after "),
            new LinkedText("dinner", "word-38"),
            new PlainText(ending));
  }

  @Test
  void a_letter_outside_ascii_ends_a_word() throws IOException {
    folder.replace("words.json", "We ____ after dinner.", "We ____ after dinneré.");

    assertThat(tokensOf("word-61", "We ____ after dinneré."))
        .containsExactly(
            new PlainText("We ____ after "),
            new LinkedText("dinner", "word-38"),
            new PlainText("é."));
  }

  @Test
  void a_unit_gives_the_forms_of_each_of_its_words_and_not_the_whole() throws IOException {
    assertThat(frameCatalog().findAnswerForms("word-62"))
        .containsExactlyInAnyOrder(
            "clean", "cleans", "cleaned", "cleaning", "cleanings", "up", "ups", "upped", "upping");
  }

  @Test
  void an_accepted_form_that_is_another_headword_gives_the_forms_of_that_headword()
      throws IOException {
    assertThat(frameCatalog().findAnswerForms("word-53"))
        .containsExactlyInAnyOrder(
            "gift", "gifts", "gifted", "gifting", "present", "presents", "presented", "presenting");
  }

  @Test
  void a_word_the_teaching_list_lacks_gives_itself() throws IOException {
    assertThat(frameCatalog().findAnswerForms("word-63")).containsExactly("laptop");
  }

  @Test
  void a_lemma_with_a_capital_gives_its_forms_in_small_letters() throws IOException {
    folder.replace("words.json", "\"lemma\": \"dinner\"", "\"lemma\": \"Dinner\"");

    assertThat(frameCatalog().findAnswerForms("word-38"))
        .containsExactlyInAnyOrder("dinner", "dinners");
  }

  private List<FrameToken> tokensOf(String wordId, String frame) throws IOException {
    return frameCatalog().findTokensOrWholeFrame(wordId, frame);
  }

  private FrameCatalog frameCatalog() throws IOException {
    return new FrameCatalogAdapter(folder.read());
  }

  @Nested
  class OnTheRecord extends FrameCatalogContractTest {

    private FrameCatalog frames;

    @BeforeEach
    void readTheRecord() throws IOException {
      frames = frameCatalog();
    }

    @Override
    protected FrameCatalog recordedFrames() {
      return frames;
    }
  }
}
