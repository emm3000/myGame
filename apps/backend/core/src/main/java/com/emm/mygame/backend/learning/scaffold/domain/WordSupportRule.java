package com.emm.mygame.backend.learning.scaffold.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class WordSupportRule {

  private static final double ON_TAP_FROM_DAYS = 7;
  private static final double DEFINITION_FROM_DAYS = 30;
  private static final double PLACED_OUT_STABILITY_DAYS = ON_TAP_FROM_DAYS;
  private static final double UNREVIEWED_STABILITY_DAYS = 0;

  private final Map<String, MemoryCard> cardsByWordId;
  private final Predicate<Lesson> placedOutLessons;
  private final Scaffold scaffold;

  public WordSupportRule(
      List<HeldCard> cards, Predicate<Lesson> placedOutLessons, Scaffold scaffold) {
    this.cardsByWordId =
        cards.stream().collect(Collectors.toUnmodifiableMap(HeldCard::wordId, HeldCard::card));
    this.placedOutLessons = placedOutLessons;
    this.scaffold = scaffold;
  }

  public WordSupport chooseSupport(LessonWord word, Lesson lesson) {
    double stabilityDays = stabilityDaysOf(word, lesson);
    SupportPlace shown =
        stabilityDays >= ON_TAP_FROM_DAYS ? SupportPlace.ON_TAP : SupportPlace.BESIDE;
    Scaffold fadedScaffold = stabilityDays >= DEFINITION_FROM_DAYS ? Scaffold.NONE : scaffold;
    return new WordSupport(
        shown, word.meaningUnder(fadedScaffold), fadedScaffold.meaningLanguage());
  }

  private double stabilityDaysOf(LessonWord word, Lesson lesson) {
    MemoryCard card = cardsByWordId.get(word.id());
    if (card != null) {
      return stabilityDaysOf(card);
    }
    return placedOutLessons.test(lesson) ? PLACED_OUT_STABILITY_DAYS : UNREVIEWED_STABILITY_DAYS;
  }

  private static double stabilityDaysOf(MemoryCard card) {
    return switch (card) {
      case EnteredCard _ -> UNREVIEWED_STABILITY_DAYS;
      case CardOnStep onStep -> onStep.memory().stability();
      case CardInReview inReview -> inReview.memory().stability();
    };
  }
}
