package com.emm.mygame.backend.learning.scaffold.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChromeLessonsTest {

  private static final ChromeLesson HOME = new ChromeLesson("home", List.of("door", "key"));
  private static final ChromeLesson STREET = new ChromeLesson("street", List.of("corner", "sign"));
  private static final ChromeLessons HOME_ALONE = new ChromeLessons(List.of(HOME));
  private static final ChromeLessons HOME_AND_STREET = new ChromeLessons(List.of(HOME, STREET));

  @Test
  void the_chrome_stays_in_the_scaffold_while_no_card_is_held() {
    assertThat(HOME_ALONE.choosePhase(Scaffold.ES, progress(Set.of(), Set.of())))
        .isEqualTo(ChromePhase.SCAFFOLD);
  }

  @Test
  void a_card_of_another_lesson_leaves_the_chrome_in_the_scaffold() {
    assertThat(HOME_ALONE.choosePhase(Scaffold.ES, progress(Set.of("meeting"), Set.of())))
        .isEqualTo(ChromePhase.SCAFFOLD);
  }

  @Test
  void one_word_held_is_enough() {
    assertThat(HOME_ALONE.choosePhase(Scaffold.ES, progress(Set.of("key"), Set.of())))
        .isEqualTo(ChromePhase.BOTH);
  }

  @Test
  void the_chrome_stays_in_the_scaffold_until_every_chrome_lesson_is_studied() {
    assertThat(HOME_AND_STREET.choosePhase(Scaffold.ES, progress(Set.of("key"), Set.of("home"))))
        .isEqualTo(ChromePhase.SCAFFOLD);
  }

  @Test
  void the_chrome_stays_in_both_languages_until_every_chrome_lesson_is_retained() {
    assertThat(
            HOME_AND_STREET.choosePhase(
                Scaffold.ES, progress(Set.of("key", "sign"), Set.of("home"))))
        .isEqualTo(ChromePhase.BOTH);
  }

  @Test
  void the_chrome_turns_english_once_every_chrome_lesson_is_retained() {
    assertThat(
            HOME_AND_STREET.choosePhase(
                Scaffold.ES, progress(Set.of("key", "sign"), Set.of("home", "street"))))
        .isEqualTo(ChromePhase.ENGLISH);
  }

  @Test
  void a_retained_lesson_with_no_card_leaves_the_chrome_in_the_scaffold() {
    assertThat(HOME_ALONE.choosePhase(Scaffold.ES, progress(Set.of(), Set.of("home"))))
        .isEqualTo(ChromePhase.SCAFFOLD);
  }

  @Test
  void the_chrome_is_english_from_the_start_with_no_scaffold() {
    assertThat(HOME_ALONE.choosePhase(Scaffold.NONE, progress(Set.of(), Set.of())))
        .isEqualTo(ChromePhase.ENGLISH);
  }

  @Test
  void refuses_to_hold_no_lesson() {
    assertThatThrownBy(() -> new ChromeLessons(List.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ChromeProgress progress(Set<String> heldWordIds, Set<String> retainedLessonIds) {
    return new ChromeProgress(heldWordIds, retainedLessonIds);
  }
}
