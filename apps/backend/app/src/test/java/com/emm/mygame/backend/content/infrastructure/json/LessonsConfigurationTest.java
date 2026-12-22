package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.emm.mygame.backend.BackendApplication;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudget;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.NestedExceptionUtils;

@SpringBootTest
class LessonsConfigurationTest extends SharedPostgres {

  private final ChromeLessons chromeLessons;
  private final LessonCatalog lessonCatalog;

  private LessonFolder folder;

  LessonsConfigurationTest(ChromeLessons chromeLessons, LessonCatalog lessonCatalog) {
    this.chromeLessons = chromeLessons;
    this.lessonCatalog = lessonCatalog;
  }

  @BeforeEach
  void copyTheRecordsLessons(@TempDir Path path) throws IOException, URISyntaxException {
    folder = LessonFolder.ofTheRecord(path);
  }

  @Test
  void the_first_lessons_of_the_shipped_curriculum_are_the_chrome_lessons() {
    assertThat(chromeLessons.lessons())
        .hasSize(16)
        .first()
        .extracting(ChromeLesson::id)
        .isEqualTo("lesson-1");
  }

  @Test
  void the_shipped_catalog_starts_with_the_chrome_lessons() {
    assertThat(lessonCatalog.lessons())
        .extracting(Lesson::id)
        .startsWith(chromeLessons.lessons().stream().map(ChromeLesson::id).toArray(String[]::new));
  }

  @Test
  void a_word_is_kept_for_the_seconds_the_curriculum_names() throws IOException {
    folder.replace(
        "curriculum.json", "\"keptSecondsBeforeDue\": 28800", "\"keptSecondsBeforeDue\": 60");

    assertThat(new KeptWordRuleConfiguration().keptWordRule(folder.read()).keptSecondsBeforeDue())
        .isEqualTo(60);
  }

  @Test
  void the_feedback_budget_is_the_one_the_curriculum_names() throws IOException {
    assertThat(new FeedbackBudgetConfiguration().feedbackBudget(folder.read()))
        .isEqualTo(new FeedbackBudget(20, 30));
  }

  @Test
  void the_application_does_not_start_without_a_lesson_the_curriculum_names() throws IOException {
    folder.delete("lesson-2.json");

    assertThatThrownBy(this::start).hasStackTraceContaining("lesson-2.json");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_an_unknown_field() throws IOException {
    folder.replace("lesson-2.json", "\"theme\"", "\"topic\": \"Food\", \"theme\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] is malformed")
        .hasStackTraceContaining("topic");
  }

  @Test
  void the_application_does_not_start_on_a_curriculum_with_an_unknown_field() throws IOException {
    folder.replace("curriculum.json", "\"keepGoing\"", "\"keepOn\": 1, \"keepGoing\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("keepOn");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_that_names_another_id() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2\"", "\"lesson-1\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] names lesson-1, not lesson-2");
  }

  @Test
  void the_application_does_not_start_when_no_lesson_is_chrome() throws IOException {
    folder.replace("curriculum.json", "\"chromeLessonCount\": 1", "\"chromeLessonCount\": 0");

    assertThatThrownBy(this::start).hasStackTraceContaining("there is no chrome lesson");
  }

  @Test
  void the_application_does_not_start_on_a_negative_count_of_chrome_lessons() throws IOException {
    folder.replace("curriculum.json", "\"chromeLessonCount\": 1", "\"chromeLessonCount\": -1");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("chromeLessonCount is -1");
  }

  @Test
  void the_application_does_not_start_without_the_teaching_list() throws IOException {
    folder.delete("ngsl-1.2-lemmatized-for-teaching.csv");

    assertThatThrownBy(this::start).hasStackTraceContaining("ngsl-1.2-lemmatized-for-teaching.csv");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "lessons/curriculum.json",
        "lessons/texts.json",
        "lessons/ngsl-1.2.csv",
        "lessons/ngsl-1.2-lemmatized-for-teaching.csv"
      })
  void the_native_executable_holds_each_shipped_file(String path) {
    var hints = new RuntimeHints();

    new LessonsConfiguration.ShippedFilesHints().registerHints(hints, getClass().getClassLoader());

    assertThat(RuntimeHintsPredicates.resource().forResource(path)).accepts(hints);
  }

  @Test
  void the_application_does_not_start_on_a_word_list_with_another_header() throws IOException {
    folder.replace("ngsl-1.2.csv", "Lemma,SFI Rank", "Lemma,Rank");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("ngsl-1.2.csv] is malformed")
        .hasStackTraceContaining("Lemma,Rank");
  }

  @Test
  void the_application_does_not_start_on_a_malformed_row_of_the_word_list() throws IOException {
    folder.replace("ngsl-1.2.csv", "school,146,68.05", "school,first,68.05");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("ngsl-1.2.csv] is malformed")
        .hasStackTraceContaining("school,first,68.05");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_word_the_lexicon_lacks() throws IOException {
    folder.replace("lesson-2.json", "lesson-2-1", "word-900");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] names word-900, which is not in the lexicon");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_no_word() throws IOException {
    folder.replace("lesson-2.json", "\"lesson-2-1\"", "");

    assertThatThrownBy(this::start).hasStackTraceContaining("lesson-2.json] is malformed");
  }

  @Test
  void the_application_does_not_start_on_a_rank_past_the_last_band() throws IOException {
    folder.replace("ngsl-1.2.csv", "plate,1705,", "plate,3001,");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("ngsl-1.2.csv] is malformed")
        .hasStackTraceContaining("plate ranks 3001, past the last band");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_no_lemma() throws IOException {
    folder.replace("words.json", "\"lemma\": \"plate\",", "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word needs an id, a lemma and a gloss");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_of_an_unknown_source() throws IOException {
    folder.replace(
        "words.json", "\"lemma\": \"plate\"", "\"source\": \"wrok\", \"lemma\": \"plate\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("\"wrok\": not one of the values accepted");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_a_blank_id() throws IOException {
    folder.replace("words.json", "\"id\": \"word-9\"", "\"id\": \"\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word has a blank id, lemma or definition");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_a_blank_lemma() throws IOException {
    folder.replace("words.json", "\"lemma\": \"plate\"", "\"lemma\": \"\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word has a blank id, lemma or definition");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_a_blank_definition()
      throws IOException {
    folder.replace("words.json", "\"a very young person\"", "\"\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word has a blank id, lemma or definition");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_a_blank_spanish_gloss()
      throws IOException {
    folder.replace("words.json", "\"casa\"", "\"\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word has a blank Spanish gloss");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_no_id() throws IOException {
    folder.replace("words.json", "\"id\": \"word-9\",", "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word needs an id, a lemma and a gloss");
  }

  @Test
  void the_application_does_not_start_on_a_lexicon_word_with_no_gloss() throws IOException {
    folder.replace("words.json", "\"gloss\": { \"es\": \"casa\" },", "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("a word needs an id, a lemma and a gloss");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"curriculum.json", "words.json", "lesson-2.json", "grammar.json", "texts.json"})
  void the_lessons_are_not_read_from_a_file_that_holds_null(String name) throws IOException {
    folder.write(name, "null");

    assertThatThrownBy(folder::read).hasMessageContaining(name + "] is malformed");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          curriculum.json | {"chromeLessonCount": 1, "lessonIds": ["lesson-1", null], "keepGoing": {"wordsPerRead": 10, "secondsBeforeDue": 86400}, "keptSecondsBeforeDue": 28800, "wordsToWorkOn": {"misses": 2, "lastReviews": 6, "wordsPerRead": 10}, "feedbackBudget": {"requestsPerPlayer": 20, "requestsPerGame": 30}}
          words.json      | [null]
          lesson-2.json   | {"id": "lesson-2", "theme": "In the kitchen", "wordIds": [null]}
          grammar.json    | {"structures": [null]}
          grammar.json    | {"structures": [{"frameWords": [null]}]}
          """)
  void the_lessons_are_not_read_from_a_list_that_holds_null(String name, String text)
      throws IOException {
    folder.write(name, text);

    assertThatThrownBy(folder::read)
        .hasMessageContaining(name + "] is malformed")
        .hasStackTraceContaining("is null");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          curriculum.json | ["lesson-1", "lesson-2", "lesson-3", "lesson-4", "lesson-5"] | null
          words.json      | "id": "word-9"                                               | "id": null
          lesson-2.json   | ["lesson-2-1"]                                               | null
          grammar.json    | ["be", "this", "my"]                                         | null
          """)
  void the_lessons_are_not_read_from_a_field_that_holds_null(
      String name, String field, String replacement) throws IOException {
    folder.replace(name, field, replacement);

    assertThatThrownBy(folder::read).hasMessageContaining(name + "] is malformed");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_no_theme() throws IOException {
    folder.replace("lesson-2.json", "\"theme\": \"In the kitchen\",", "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] is malformed")
        .hasStackTraceContaining("a lesson needs a theme");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_with_a_blank_theme() throws IOException {
    folder.replace("lesson-2.json", "In the kitchen", "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("lesson-2.json] is malformed")
        .hasStackTraceContaining("a lesson needs a theme");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "'\"keepGoing\": { \"wordsPerRead\": 10, \"secondsBeforeDue\": 86400 },' | keepGoing",
        "'\"keptSecondsBeforeDue\": 28800,' | keptSecondsBeforeDue",
        "'\"wordsToWorkOn\": { \"misses\": 2, \"lastReviews\": 6, \"wordsPerRead\": 10 },'"
            + " | wordsToWorkOn",
        "',\n  \"feedbackBudget\": { \"requestsPerPlayer\": 20, \"requestsPerGame\": 30 }'"
            + " | feedbackBudget"
      })
  void the_application_does_not_start_on_a_curriculum_that_lacks_a_term(String field, String term)
      throws IOException {
    folder.replace("curriculum.json", field, "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining(term);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          keepGoing.wordsPerRead           | { "wordsPerRead": 10      | { "wordsPerRead": 0
          keepGoing.secondsBeforeDue       | "secondsBeforeDue": 86400 | "secondsBeforeDue": 0
          keptSecondsBeforeDue             | 28800                     | 0
          wordsToWorkOn.misses             | "misses": 2               | "misses": 0
          wordsToWorkOn.lastReviews        | "lastReviews": 6          | "lastReviews": 0
          wordsToWorkOn.wordsPerRead       | 6, "wordsPerRead": 10     | 6, "wordsPerRead": 0
          feedbackBudget.requestsPerPlayer | "requestsPerPlayer": 20   | "requestsPerPlayer": 0
          feedbackBudget.requestsPerGame   | "requestsPerGame": 30     | "requestsPerGame": 0
          """)
  void the_application_does_not_start_on_a_curriculum_term_of_zero(
      String term, String found, String zeroed) throws IOException {
    folder.replace("curriculum.json", found, zeroed);

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining(term + " is 0");
  }

  @Test
  void the_application_does_not_start_on_a_curriculum_that_names_no_lesson() throws IOException {
    folder.replace(
        "curriculum.json",
        "[\"lesson-1\", \"lesson-2\", \"lesson-3\", \"lesson-4\", \"lesson-5\"]",
        "[]");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("a curriculum names no lesson");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_word_with_no_spanish_gloss() throws IOException {
    folder.replace("words.json", "{ \"es\": \"cocina\" }", "{}");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("word lesson-2-1 of lesson lesson-2 has no Spanish gloss");
  }

  @Test
  void the_application_does_not_start_on_a_lesson_word_with_no_definition() throws IOException {
    folder.replace("words.json", ",\n    \"definition\": \"the room where you cook\"", "");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("word lesson-2-1 of lesson lesson-2 has no definition");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          "partOfSpeech": "verb", | '' | a word needs a partOfSpeech
          "partOfSpeech": "verb" | "partOfSpeech": "article" | "article": not one of the values accepted
          "partOfSpeech": "verb" | "partOfSpeech": 1 | deserialize Enum value out of number
          "phave" | 0 | deserialize Enum value out of number
          "source": "phave" | "source": "phrase" | a phrase unit, and only a phrase unit, is a phrase
          "partOfSpeech": "verb" | "partOfSpeech": "phrase" | a phrase unit, and only a phrase unit, is a phrase
          "frames": [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }], | '' | a word needs a frame
          [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }] | [] | a word needs a frame
          [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }] | [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }, { "frame": "A gift.", "gappedFrame": "A ____.", "fromLessonId": "lesson-3" }, { "frame": "A gift.", "gappedFrame": "A ____.", "fromLessonId": "lesson-3" }, { "frame": "A gift.", "gappedFrame": "A ____.", "fromLessonId": "lesson-3" }] | a word has 4 frames, over the 3 it may hold
          "frame": "This is my gift.", "gappedFrame": "This is my ____." | "frame": "This is my gift.", "gappedFrame": "This is my ____.", "fromLessonId": "lesson-3" | the first frame of a word names a lesson
          [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }] | [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }, { "frame": "A gift.", "gappedFrame": "A ____." }] | a later frame of a word names no lesson
          "frame": "This is my gift.", "gappedFrame": "This is my ____." | "frame": "This is my gift.", "gappedFrame": "This is my ____.", "hint": "a box" | "hint"
          "partOfSpeech": "verb" | "partOfSpeech": "verb", "level": 1 | "level"
          { "es": "casa" } | { "es": "casa", "fr": "maison" } | "fr"
          "frame": "This is my gift.",  | '' | frame is missing
          "frame": "This is my gift." | "frame": "" | frame is blank
          "frame": "This is my gift.", "gappedFrame": "This is my ____." | "frame": "This is my gift." | gappedFrame is missing
          "frame": "This is my gift.", "gappedFrame": "This is my ____." | "frame": "This is my gift.", "gappedFrame": "" | gappedFrame is blank
          [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }] | [{ "frame": "This is my gift.", "gappedFrame": "This is my ____." }, { "frame": "A gift.", "gappedFrame": "A ____.", "fromLessonId": "" }] | fromLessonId is blank
          ["glass"] | [] | noCardSense is empty
          ["glass"] | ["Glass"] | noCardSense holds "Glass", not one lowercase word
          ["present"] | ["present", ""] | acceptedForms holds a blank text
          { "left": "leave" } | { "": "leave" } | homographs holds a blank text
          { "left": "leave" } | { "left": "" } | homographs holds a blank text
          "isOffList": true | "isOffList": false | isOffList is false
          ["laptops"] | [] | inflectedForms is empty
          ["laptops"] | ["laptops", ""] | inflectedForms holds a blank text
          """)
  void the_lessons_are_not_read_from_a_lexicon_word_out_of_shape(
      String found, String replacement, String refusal) throws IOException {
    folder.replace("words.json", found, replacement);

    assertThatThrownBy(folder::read)
        .hasMessageContaining("words.json] is malformed")
        .hasStackTraceContaining(refusal);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          "irregularVerbs": [] | "irregularVerbs": [], "nouns": [] | "nouns"
          "name": "Present of be" | "name": "Present of be", "level": 1 | "level"
          "name": "Present of be", | '' | name is missing
          "Present of be" | "" | name is blank
          "cefr": "Pre-A1", | '' | a structure needs a cefr
          "Pre-A1" | "A1" | "A1": not one of the values accepted
          "Pre-A1" | 0 | deserialize Enum value out of number
          "Pre-A1" | "A1.1" | a structure above Pre-A1 names its cefrjItem
          "cefr": "Pre-A1" | "cefr": "Pre-A1", "cefrjItem": "" | cefrjItem is blank
          "admittingLessonId": "lesson-1", | '' | admittingLessonId is missing
          "lesson-1" | "" | admittingLessonId is blank
          "frameWords": ["be", "this", "my"], | '' | frameWords is missing
          ["be", "this", "my"] | ["be", ""] | frameWords holds a blank text
          ["is"] | ["is", ""] | inflections holds a blank text
          "irregularVerbs": [] | "irregularVerbs": [{ "past": "went", "pastParticiple": "gone" }] | lemma is missing
          "irregularVerbs": [] | "irregularVerbs": [{ "lemma": "", "past": "went", "pastParticiple": "gone" }] | lemma is blank
          "irregularVerbs": [] | "irregularVerbs": [{ "lemma": "go", "pastParticiple": "gone" }] | past is missing
          "irregularVerbs": [] | "irregularVerbs": [{ "lemma": "go", "past": "", "pastParticiple": "gone" }] | past is blank
          "irregularVerbs": [] | "irregularVerbs": [{ "lemma": "go", "past": "went" }] | pastParticiple is missing
          "irregularVerbs": [] | "irregularVerbs": [{ "lemma": "go", "past": "went", "pastParticiple": "" }] | pastParticiple is blank
          "irregularVerbs": [] | "irregularVerbs": [{ "lemma": "go", "past": "went", "pastParticiple": "gone", "gloss": "ir" }] | "gloss"
          """)
  void the_lessons_are_not_read_from_a_grammar_out_of_shape(
      String found, String replacement, String refusal) throws IOException {
    folder.replace("grammar.json", found, replacement);

    assertThatThrownBy(folder::read)
        .hasMessageContaining("grammar.json] is malformed")
        .hasStackTraceContaining(refusal);
  }

  @Test
  void the_lessons_are_not_read_from_a_structure_with_no_inflections() throws IOException {
    folder.replace("grammar.json", ",\n      \"inflections\": [\"is\"]", "");

    assertThatThrownBy(folder::read)
        .hasMessageContaining("grammar.json] is malformed")
        .hasStackTraceContaining("inflections is missing");
  }

  @Test
  void the_lessons_are_not_read_from_a_grammar_with_no_irregular_verbs() throws IOException {
    folder.replace("grammar.json", ",\n  \"irregularVerbs\": []", "");

    assertThatThrownBy(folder::read)
        .hasMessageContaining("grammar.json] is malformed")
        .hasStackTraceContaining("a grammar needs irregularVerbs");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"{\"structures\": [], \"irregularVerbs\": []}", "{\"irregularVerbs\": []}"})
  void the_lessons_are_not_read_from_a_grammar_with_no_structure(String text) throws IOException {
    folder.write("grammar.json", text);

    assertThatThrownBy(folder::read)
        .hasMessageContaining("grammar.json] is malformed")
        .hasStackTraceContaining("a grammar needs a structure");
  }

  @Test
  void the_application_does_not_start_on_a_null_in_an_optional_field() throws IOException {
    folder.replace("words.json", "\"a very young person\"", "null");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("words.json] is malformed")
        .hasStackTraceContaining("/definition\" is null");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      textBlock =
          """
          ["present"] | acceptedForms
          { "left": "leave" } | homographs
          ["glass"] | noCardSense
          "lesson-3" | fromLessonId
          ["laptops"] | inflectedForms
          "phave" | source
          true | isOffList
          """)
  void the_lessons_are_not_read_from_an_optional_field_of_a_word_that_holds_null(
      String found, String field) throws IOException {
    folder.replace("words.json", found, "null");

    assertThatThrownBy(folder::read)
        .hasMessageContaining("words.json] is malformed")
        .hasStackTraceContaining(field + "\" is null");
  }

  @Test
  void the_application_does_not_start_on_a_count_of_chrome_lessons_sent_as_text()
      throws IOException {
    folder.replace("curriculum.json", "\"chromeLessonCount\": 1", "\"chromeLessonCount\": \"1\"");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("chromeLessonCount");
  }

  @Test
  void the_application_does_not_start_on_a_count_of_chrome_lessons_with_a_fraction()
      throws IOException {
    folder.replace("curriculum.json", "\"chromeLessonCount\": 1", "\"chromeLessonCount\": 1.5");

    assertThatThrownBy(this::start)
        .hasStackTraceContaining("curriculum.json] is malformed")
        .hasStackTraceContaining("chromeLessonCount");
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"1\"", "1.5"})
  void the_lesson_folder_reads_a_count_as_the_application_does(String count) throws IOException {
    folder.replace(
        "curriculum.json", "\"chromeLessonCount\": 1", "\"chromeLessonCount\": " + count);

    assertThat(refusalOf(folder::read)).isEqualTo(refusalOf(this::start));
  }

  private static Optional<String> refusalOf(ThrowingCallable reading) {
    return Optional.ofNullable(catchThrowable(reading))
        .map(NestedExceptionUtils::getMostSpecificCause)
        .map(Throwable::getMessage);
  }

  private void start() {
    new SpringApplicationBuilder(BackendApplication.class)
        .run(
            "--server.port=0",
            "--spring.data.jpa.repositories.bootstrap-mode=lazy",
            "--mygame.lessons=" + folder.uri(),
            "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
            "--spring.datasource.username=" + POSTGRES.getUsername(),
            "--spring.datasource.password=" + POSTGRES.getPassword())
        .close();
  }
}
