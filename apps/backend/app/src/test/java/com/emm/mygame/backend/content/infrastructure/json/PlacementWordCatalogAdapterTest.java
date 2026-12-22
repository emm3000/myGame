package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandWord;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalog;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalogContractTest;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PlacementWordCatalogAdapterTest {

  private LessonFolder folder;

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @Test
  void the_words_of_a_band_come_in_the_order_of_the_lexicon() throws IOException {
    assertThat(headwordsOf(Band.ONE)).startsWith("home", "story", "history", "child");
  }

  @Test
  void a_frame_word_is_not_asked() throws IOException {
    folder.replace("grammar.json", "\"my\"", "\"Story\"");

    assertThat(headwordsOf(Band.ONE)).contains("child").doesNotContain("story");
  }

  @Test
  void a_word_with_no_spanish_gloss_is_not_asked() throws IOException {
    folder.replace("words.json", "{ \"es\": \"casa\" }", "{}");

    assertThat(headwordsOf(Band.ONE)).contains("child").doesNotContain("house");
  }

  @Test
  void a_word_with_no_definition_is_not_asked() throws IOException {
    folder.replace(
        "words.json",
        ",\n    \"definition\": \"something you tell about people and what they did\"",
        "");

    assertThat(headwordsOf(Band.ONE)).contains("child").doesNotContain("story");
  }

  @Test
  void a_word_off_the_list_is_not_asked() throws IOException {
    folder.replace("ngsl-1.2.csv", "house,165", "cellar,165");

    assertThat(List.of(Band.values()))
        .allSatisfy(band -> assertThat(headwordsOf(band)).doesNotContain("house"));
  }

  @Test
  void a_word_of_a_chrome_lesson_is_chrome() throws IOException {
    assertThat(placementWords().findPlacementWords(Band.ONE))
        .filteredOn(PlacementWord::isChrome)
        .extracting(PlacementWord::headword)
        .containsExactly("home");
  }

  @ParameterizedTest
  @EnumSource(Band.class)
  void every_word_asked_of_a_band_is_one_the_band_lists(Band band) throws IOException {
    folder.replace("grammar.json", "\"my\"", "\"Story\"");
    List<String> listed =
        new BandCatalogAdapter(folder.read())
            .findWordsOfBand(band).stream().map(BandWord::headword).toList();

    assertThat(listed).containsAll(headwordsOf(band));
  }

  private List<String> headwordsOf(Band band) throws IOException {
    return placementWords().findPlacementWords(band).stream().map(PlacementWord::headword).toList();
  }

  private PlacementWordCatalog placementWords() throws IOException {
    return new PlacementWordCatalogAdapter(folder.read());
  }

  @Nested
  class OnFiles extends PlacementWordCatalogContractTest {

    private final DraftedLessons lessons;

    OnFiles(@TempDir Path path) {
      lessons = new DraftedLessons(path);
    }

    @Override
    protected void add(Band band, PlacementWord word) {
      lessons.addRow(band, word.headword());
      lessons.addEntry(word.id(), word.word(), word.gloss(), word.definition());
      if (word.isChrome()) {
        lessons.addChromeLesson(word.id());
      }
    }

    @Override
    protected PlacementWordCatalog placementWords() {
      return new PlacementWordCatalogAdapter(lessons.read());
    }
  }
}
