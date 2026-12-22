package com.emm.mygame.backend.content.infrastructure.json.frames;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.content.infrastructure.json.LessonFiles;
import com.emm.mygame.backend.content.infrastructure.json.LessonFolder;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WrittenFormsTest {

  private static final String TEACHING_LIST = "ngsl-1.2-lemmatized-for-teaching.csv";

  private final Locale defaultLocale = Locale.getDefault();

  private LessonFolder folder;

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @AfterEach
  void restoreTheDefaultLocale() {
    Locale.setDefault(defaultLocale);
  }

  @Test
  void a_form_no_list_holds_is_unknown() throws IOException {
    assertThat(readingOf("zyx")).isEqualTo(new UnknownForm());
  }

  @Test
  void an_inflected_form_is_read_as_its_headword() throws IOException {
    folder.write(TEACHING_LIST, "go,goes,went,gone,going\r\n");

    assertThat(readingOf("went")).isEqualTo(new KnownWord("go"));
  }

  @Test
  void a_headword_is_read_as_itself() throws IOException {
    folder.write(TEACHING_LIST, "go,goes,went,gone,going\r\n");

    assertThat(readingOf("go")).isEqualTo(new KnownWord("go"));
  }

  @Test
  void a_remark_of_the_list_is_no_form() throws IOException {
    folder.write(TEACHING_LIST, "## FOUND, past tense of FIND\r\n\r\ngo,went\r\n");

    assertThat(readingOf("## found")).isEqualTo(new UnknownForm());
  }

  @Test
  void a_form_of_two_headwords_with_no_name_is_an_unnamed_homograph() throws IOException {
    folder.write(TEACHING_LIST, "leave,leaves,left\r\nleft,lefts\r\n");

    assertThat(readingOf("left")).isEqualTo(new UnnamedHomograph());
  }

  @Test
  void a_homograph_is_read_as_the_headword_the_content_names() throws IOException {
    folder.write(TEACHING_LIST, "leave,leaves,left\r\nleft,lefts\r\n");

    assertThat(readingOf("left", Map.of("left", "leave"))).isEqualTo(new KnownWord("leave"));
  }

  @Test
  void a_homograph_named_as_a_word_it_cannot_be_is_impossible() throws IOException {
    folder.write(TEACHING_LIST, "leave,leaves,left\r\nleft,lefts\r\n");

    assertThat(readingOf("left", Map.of("left", "go"))).isEqualTo(new ImpossibleHomograph("go"));
  }

  @Test
  void an_inflected_form_of_an_off_list_word_is_read_as_its_lemma() throws IOException {
    assertThat(readingOf("laptops")).isEqualTo(new KnownWord("laptop"));
  }

  @Test
  void an_accepted_form_of_an_off_list_word_is_read_as_its_lemma() throws IOException {
    folder.replace(
        "words.json",
        "\"inflectedForms\": [\"laptops\"]",
        "\"acceptedForms\": [\"notebook\"], \"inflectedForms\": [\"laptops\"]");

    assertThat(readingOf("notebook")).isEqualTo(new KnownWord("laptop"));
  }

  @Test
  void a_listed_form_that_an_off_list_word_shares_is_an_unnamed_homograph() throws IOException {
    folder.write(TEACHING_LIST, "tablet,laptops\r\n");

    assertThat(readingOf("laptops")).isEqualTo(new UnnamedHomograph());
  }

  @Test
  void a_form_in_capitals_is_read_under_a_turkish_default_locale() throws IOException {
    folder.write(TEACHING_LIST, "INVITE,INVITED\r\n");
    Locale.setDefault(Locale.forLanguageTag("tr"));

    assertThat(readingOf("INVITED")).isEqualTo(new KnownWord("invite"));
  }

  private Reading readingOf(String form) throws IOException {
    return readingOf(form, Map.of());
  }

  private Reading readingOf(String form, Map<String, String> homographs) throws IOException {
    LessonFiles files = folder.read();
    return new WrittenForms(files.teachingList(), files.lexicon()).readingOf(form, homographs);
  }
}
