package com.emm.mygame.backend.placement.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlacementQuestionsTest {

  private static final List<String> SIX_WORDS =
      List.of("word-1", "word-2", "word-3", "word-4", "word-5", "word-6");

  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();
  private final PlacementQuestions questions = new PlacementQuestions(words);

  @Test
  void asks_the_sampled_words_in_the_order_drawn() {
    addWords(SIX_WORDS);

    assertThat(ask(Scaffold.ES, List.of("word-3", "word-1")))
        .extracting(question -> question.word().id())
        .containsExactly("word-3", "word-1");
  }

  @Test
  void offers_at_most_four_choices() {
    addWords(SIX_WORDS);

    assertThat(ask(Scaffold.ES, SIX_WORDS))
        .allSatisfy(question -> assertThat(question.choices()).hasSize(4));
  }

  @Test
  void always_offers_the_asked_word_among_the_choices() {
    addWords(SIX_WORDS);

    assertThat(ask(Scaffold.ES, SIX_WORDS))
        .allSatisfy(question -> assertThat(offeredIdsOf(question)).contains(question.word().id()));
  }

  @Test
  void offers_the_choices_hono_offers_in_its_order() {
    addWords(SIX_WORDS);

    assertThat(ask(Scaffold.ES, SIX_WORDS).getFirst().choices())
        .extracting(PlacementChoice::choiceId, choice -> choice.word().id())
        .containsExactly(
            tuple("38d08d90", "word-5"),
            tuple("5656d7ff", "word-1"),
            tuple("85716c7f", "word-4"),
            tuple("b23d4c7b", "word-3"));
  }

  @Test
  void orders_two_words_of_one_hash_by_id() {
    addWords(List.of("word-asked", "word-94279", "word-126654"));

    assertThat(firstOfferedIds(Scaffold.ES, "word-asked", "word-94279", "word-126654"))
        .containsExactly("word-126654", "word-94279", "word-asked");
  }

  @Test
  void gives_each_of_two_words_of_one_hash_its_own_choice_id() {
    List<String> askedAndTwins = List.of("word-asked", "word-94279", "word-126654");
    addWords(askedAndTwins);

    assertThat(ask(Scaffold.ES, askedAndTwins).getFirst().choices())
        .extracting(PlacementChoice::choiceId)
        .containsExactlyInAnyOrder("851a2f6d", "77131bbf", "b6dc054f");
  }

  @Test
  void offers_no_other_word_of_the_asked_gloss_under_es() {
    addWord("word-home", "casa", "where you live");
    addWord("word-house", "casa", "a building people live in");
    addWord("word-food", "comida", "what you eat");

    assertThat(firstOfferedIds(Scaffold.ES, "word-home", "word-house", "word-food"))
        .containsExactlyInAnyOrder("word-home", "word-food");
  }

  @Test
  void offers_no_gloss_twice_among_the_other_words_under_es() {
    addWord("word-food", "comida", "what you eat");
    addWord("word-home", "casa", "where you live");
    addWord("word-house", "casa", "a building people live in");

    assertThat(firstOfferedIds(Scaffold.ES, "word-food", "word-home", "word-house"))
        .containsExactlyInAnyOrder("word-food", "word-house");
  }

  @Test
  void offers_words_of_one_gloss_apart_under_none_when_their_definitions_differ() {
    addWord("word-home", "casa", "where you live");
    addWord("word-house", "casa", "a building people live in");
    addWord("word-food", "comida", "what you eat");

    assertThat(firstOfferedIds(Scaffold.NONE, "word-home", "word-house", "word-food"))
        .containsExactlyInAnyOrder("word-home", "word-house", "word-food");
  }

  @Test
  void offers_no_definition_twice_under_none() {
    addWord("word-food", "comida", "what you eat");
    addWord("word-home", "hogar", "where you live");
    addWord("word-house", "casa", "where you live");

    assertThat(firstOfferedIds(Scaffold.NONE, "word-food", "word-home", "word-house"))
        .containsExactlyInAnyOrder("word-food", "word-house");
  }

  @Test
  void neither_asks_nor_offers_a_sampled_word_that_left_the_lessons() {
    addWords(List.of("word-1", "word-3"));

    assertThat(ask(Scaffold.ES, List.of("word-1", "word-2", "word-3")))
        .extracting(PlacementQuestionsTest::offeredIdsOf)
        .hasSize(2)
        .allSatisfy(
            offeredIds -> assertThat(offeredIds).containsExactlyInAnyOrder("word-1", "word-3"));
  }

  private List<PlacementQuestion> ask(Scaffold scaffold, List<String> wordIds) {
    return questions.buildQuestions(new PlacementSample(Band.ONE, wordIds), scaffold);
  }

  private List<String> firstOfferedIds(Scaffold scaffold, String... wordIds) {
    return offeredIdsOf(ask(scaffold, List.of(wordIds)).getFirst());
  }

  private static List<String> offeredIdsOf(PlacementQuestion question) {
    return question.choices().stream().map(choice -> choice.word().id()).toList();
  }

  private void addWords(List<String> ids) {
    ids.forEach(id -> addWord(id, "gloss-" + id, "definition-" + id));
  }

  private void addWord(String id, String gloss, String definition) {
    words.add(Band.ONE, new PlacementWord(id, id, id, gloss, definition, false));
  }
}
