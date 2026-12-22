package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalogContractTest;
import com.emm.mygame.backend.learning.curriculum.domain.BandWord;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BandCatalogAdapterTest {

  private LessonFolder folder;

  @BeforeEach
  void copyTheRecordsFirstTwoLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
    folder.replace("curriculum.json", ", \"lesson-3\", \"lesson-4\", \"lesson-5\"", "");
  }

  @Test
  void a_frame_word_is_in_no_band() throws IOException {
    folder.replace("grammar.json", "\"my\"", "\"School\"");

    assertThat(bandCatalog().findWordsOfBand(Band.ONE))
        .extracting(BandWord::headword)
        .contains("child")
        .doesNotContain("school");
  }

  @Test
  void only_the_words_of_the_chrome_lessons_are_chrome() throws IOException {
    assertThat(bandCatalog().findWordsOfBand(Band.ONE))
        .filteredOn(BandWord::isChrome)
        .extracting(BandWord::headword)
        .containsExactly("home");
  }

  @Test
  void a_word_is_chrome_in_any_letter_case() throws IOException {
    folder.replace("words.json", "\"lemma\": \"home\"", "\"lemma\": \"Home\"");

    assertThat(bandCatalog().findWordsOfBand(Band.ONE)).contains(new BandWord("home", true));
  }

  @Test
  void a_chrome_lesson_gives_its_band_no_lesson() throws IOException {
    assertThat(bandCatalog().hasLessons(Band.ONE)).isFalse();
  }

  @Test
  void a_chrome_lesson_is_of_no_band() throws IOException {
    assertThat(bandCatalog().findBandOfLesson("lesson-1")).isEmpty();
  }

  @Test
  void a_unit_lesson_is_of_no_band() throws IOException {
    folder.replace("words.json", "\"lemma\": \"kitchen\"", "\"lemma\": \"clean up\"");

    assertThat(bandCatalog().findBandOfLesson("lesson-2")).isEmpty();
  }

  @Test
  void a_work_lesson_is_of_no_band() throws IOException {
    folder.replace(
        "words.json", "\"lemma\": \"kitchen\"", "\"source\": \"work\", \"lemma\": \"kitchen\"");

    assertThat(bandCatalog().findBandOfLesson("lesson-2")).isEmpty();
  }

  @Test
  void a_lesson_of_two_bands_is_of_the_one_of_its_lowest_rank() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2-1\"", "\"lesson-2-1\", \"word-3\"");

    assertThat(bandCatalog().findBandOfLesson("lesson-2")).contains(Band.ONE);
  }

  @Test
  void a_lesson_the_curriculum_names_twice_has_its_band() throws IOException {
    folder.replace("curriculum.json", "\"lesson-2\"", "\"lesson-2\", \"lesson-2\"");

    assertThat(bandCatalog().findBandOfLesson("lesson-2")).contains(Band.TWO);
  }

  @Test
  void a_lesson_after_the_chrome_ones_gives_its_band_a_lesson() throws IOException {
    assertThat(bandCatalog().hasLessons(Band.TWO)).isTrue();
  }

  @Test
  void a_lesson_of_units_gives_its_band_no_lesson() throws IOException {
    folder.replace("words.json", "\"lemma\": \"kitchen\"", "\"lemma\": \"clean up\"");

    assertThat(bandCatalog().hasLessons(Band.TWO)).isFalse();
  }

  @Test
  void a_lesson_of_work_words_gives_its_band_no_lesson() throws IOException {
    folder.replace(
        "words.json", "\"lemma\": \"kitchen\"", "\"source\": \"work\", \"lemma\": \"kitchen\"");

    assertThat(bandCatalog().hasLessons(Band.TWO)).isFalse();
  }

  @Test
  void a_lesson_is_of_the_band_of_its_lowest_rank() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2-1\"", "\"lesson-2-1\", \"word-3\"");

    assertThat(bandCatalog().hasLessons(Band.ONE)).isTrue();
  }

  @Test
  void a_lesson_that_teaches_no_word_of_the_list_is_refused() throws IOException {
    folder.replace("ngsl-1.2.csv", "kitchen,", "cellar,");

    assertThatThrownBy(this::bandCatalog).hasMessage("lesson-2 teaches no word of ngsl-1.2.csv");
  }

  @Test
  void a_lesson_of_a_unit_and_a_listed_word_gives_its_band_a_lesson() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2-1\"", "\"lesson-2-1\", \"word-32\"");
    folder.replace("words.json", "\"lemma\": \"glass\"", "\"lemma\": \"clean up\"");

    assertThat(bandCatalog().hasLessons(Band.TWO)).isTrue();
  }

  @Test
  void a_lesson_of_a_work_word_and_a_listed_word_gives_its_band_a_lesson() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2-1\"", "\"lesson-2-1\", \"word-32\"");
    folder.replace(
        "words.json", "\"lemma\": \"glass\"", "\"source\": \"work\", \"lemma\": \"glass\"");

    assertThat(bandCatalog().hasLessons(Band.TWO)).isTrue();
  }

  @Test
  void a_lesson_teaches_the_first_of_two_entries_with_one_id() throws IOException {
    folder.replace(
        "words.json",
        "\"id\": \"word-32\",\n    \"lemma\": \"glass\"",
        "\"id\": \"lesson-2-1\",\n    \"lemma\": \"child\"");

    assertThat(bandCatalog().hasLessons(Band.TWO)).isTrue();
  }

  @Test
  void the_words_of_a_band_come_in_the_order_of_the_list() throws IOException {
    assertThat(bandCatalog().findWordsOfBand(Band.ONE))
        .extracting(BandWord::headword)
        .startsWith("child", "school", "home", "house", "book", "family");
  }

  @Test
  void rank_1000_is_in_the_first_band() throws IOException {
    folder.replace("ngsl-1.2.csv", "plate,1705,", "plate,1000,");

    assertThat(bandCatalog().findWordsOfBand(Band.ONE)).contains(new BandWord("plate", false));
  }

  @Test
  void rank_1001_is_in_the_second_band() throws IOException {
    folder.replace("ngsl-1.2.csv", "plate,1705,", "plate,1001,");

    assertThat(bandCatalog().findWordsOfBand(Band.TWO)).contains(new BandWord("plate", false));
  }

  @Test
  void a_blank_row_of_the_word_list_is_skipped() throws IOException {
    folder.replace("ngsl-1.2.csv", "school,146,", "\nschool,146,");

    assertThat(bandCatalog().findWordsOfBand(Band.ONE)).contains(new BandWord("school", false));
  }

  private BandCatalog bandCatalog() throws IOException {
    return new BandCatalogAdapter(folder.read());
  }

  @Nested
  class OnFiles extends BandCatalogContractTest {

    private final DraftedLessons lessons;

    OnFiles(@TempDir Path path) {
      lessons = new DraftedLessons(path);
    }

    @Override
    protected void listWord(Band band, String headword) {
      lessons.addRow(band, headword);
    }

    @Override
    protected void listChromeWord(Band band, String headword) {
      lessons.addRow(band, headword);
      lessons.addEntry("word-of-" + headword, headword, "glosa", "a definition");
      lessons.addChromeLesson("word-of-" + headword);
    }

    @Override
    protected String teach(Band band, String headword) {
      lessons.addEntry("word-of-" + headword, headword, "glosa", "a definition");
      return lessons.addLaterLesson("word-of-" + headword);
    }

    @Override
    protected BandCatalog bandCatalog() {
      return new BandCatalogAdapter(lessons.read());
    }
  }
}
