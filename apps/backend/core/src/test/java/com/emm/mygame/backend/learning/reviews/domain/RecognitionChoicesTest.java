package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RecognitionChoicesTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");

  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);

  private static final MemoryCard RATED =
      new CardOnStep(
          ENTERED_AT,
          StepPhase.LEARNING,
          0,
          new RecalledMemory(3, 5, ENTERED_AT.plus(Duration.ofMinutes(10)), MemoryRating.GOOD),
          false);

  private static final List<String> SEVEN_WORDS =
      List.of("home", "school", "work", "money", "food", "day", "week");

  @Test
  void a_lesson_of_seven_with_one_held_word_offers_it_alone() {
    var choices = new RecognitionChoices(lessonOf(SEVEN_WORDS), Set.of("home"));

    assertThat(wordIdsOf(choices.offerChoices(wordOf("home"), ENTERED))).containsExactly("home");
  }

  @Test
  void the_asked_word_joins_after_the_others_are_cut_to_four() {
    var choices = new RecognitionChoices(lessonOf(SEVEN_WORDS), Set.copyOf(SEVEN_WORDS));

    assertThat(wordIdsOf(choices.offerChoices(wordOf("home"), ENTERED)))
        .containsExactly("school", "money", "food", "week", "home");
  }

  @Test
  void the_asked_word_takes_its_place_among_the_others() {
    var choices = new RecognitionChoices(lessonOf(SEVEN_WORDS), Set.copyOf(SEVEN_WORDS));

    assertThat(wordIdsOf(choices.offerChoices(wordOf("money"), ENTERED)))
        .containsExactly("school", "money", "food", "week", "work");
  }

  @Test
  void the_choice_ids_of_a_lesson_of_the_record_are_those_of_hono() {
    List<String> recordLesson3 =
        List.of("word-38", "word-32", "word-60", "word-53", "word-48", "word-61");
    var choices = new RecognitionChoices(lessonOf(recordLesson3), Set.copyOf(recordLesson3));

    assertThat(choiceIdsOf(choices.offerChoices(wordOf("word-48"), ENTERED)))
        .containsExactly("392234de", "4b06ea60", "69bdaef5", "749c496e", "b6c25682");
  }

  @Test
  void a_lesson_of_one_word_offers_one_choice() {
    var choices = new RecognitionChoices(lessonOf(List.of("lesson-1-1")), Set.of("lesson-1-1"));

    assertThat(choiceIdsOf(choices.offerChoices(wordOf("lesson-1-1"), ENTERED)))
        .containsExactly("ee8e6fc0");
  }

  @Test
  void two_words_whose_hashes_collide_take_two_ids() {
    List<String> colliding = List.of("word-17046", "word-152180");
    var choices = new RecognitionChoices(lessonOf(colliding), Set.copyOf(colliding));

    assertThat(choices.offerChoices(wordOf("word-17046"), ENTERED))
        .containsExactly(
            new RecognitionChoice("76b043b3", wordOf("word-152180")),
            new RecognitionChoice("40b78817", wordOf("word-17046")));
  }

  @Test
  void the_order_changes_once_the_card_is_rated() {
    var choices = new RecognitionChoices(lessonOf(SEVEN_WORDS), Set.copyOf(SEVEN_WORDS));

    assertThat(wordIdsOf(choices.offerChoices(wordOf("home"), RATED)))
        .containsExactly("home", "money", "school", "food", "work");
  }

  @Test
  void a_choice_id_shown_before_the_rating_is_unknown_after_it() {
    var choices = new RecognitionChoices(lessonOf(SEVEN_WORDS), Set.copyOf(SEVEN_WORDS));
    List<String> shownBefore = choiceIdsOf(choices.offerChoices(wordOf("home"), ENTERED));

    assertThat(choiceIdsOf(choices.offerChoices(wordOf("home"), RATED)))
        .doesNotContainAnyElementsOf(shownBefore);
  }

  private static List<String> choiceIdsOf(List<RecognitionChoice> choices) {
    return choices.stream().map(RecognitionChoice::choiceId).toList();
  }

  private static List<String> wordIdsOf(List<RecognitionChoice> choices) {
    return choices.stream().map(choice -> choice.word().id()).toList();
  }

  private static Lesson lessonOf(List<String> wordIds) {
    Stream<LessonWord> words = wordIds.stream().map(RecognitionChoicesTest::wordOf);
    return new Lesson("lesson-1", "At home", LessonTopic.DAY_TO_DAY, words.toList());
  }

  private static LessonWord wordOf(String id) {
    return new LessonWord(
        id,
        List.of(id),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
