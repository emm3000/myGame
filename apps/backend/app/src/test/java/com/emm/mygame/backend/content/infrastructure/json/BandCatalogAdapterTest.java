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
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @Test
  void a_frame_word_is_in_no_band() throws IOException {
    folder.replace("grammar.json", "\"my\"", "\"School\"");

    assertThat(bandCatalog().wordsOfBand(Band.ONE))
        .contains(new BandWord("child"))
        .doesNotContain(new BandWord("school"));
  }

  @Test
  void a_chrome_lesson_gives_its_band_no_lesson() throws IOException {
    assertThat(bandCatalog().hasLessons(Band.ONE)).isFalse();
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
    protected void teach(Band band, String headword) {
      lessons.addEntry("word-of-" + headword, headword, "glosa", "a definition");
      lessons.addLaterLessonOf("word-of-" + headword);
    }

    @Override
    protected BandCatalog bandCatalog() {
      return new BandCatalogAdapter(lessons.read());
    }
  }
}
