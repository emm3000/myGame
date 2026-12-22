package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class KeepGoingWords {

  private final LessonCatalog lessonCatalog;
  private final BandCatalog bandCatalog;
  private final FrameCatalog frameCatalog;
  private final CardSchedule cardSchedule;
  private final KeepGoingTerms terms;

  public KeepGoingWords(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog,
      CardSchedule cardSchedule,
      KeepGoingTerms terms) {
    this.lessonCatalog = lessonCatalog;
    this.bandCatalog = bandCatalog;
    this.frameCatalog = frameCatalog;
    this.cardSchedule = cardSchedule;
    this.terms = terms;
  }

  public List<KeepGoingWord> offerWords(LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    var wordHelp = new WordHelp(learner, lessonCatalog, bandCatalog, frameCatalog);
    var frameDraw = new FrameDraw(findStage(learner));
    return findReadableCards(snapshot).stream()
        .flatMap(held -> findTaughtCard(held).stream())
        .limit(terms.wordsPerRead())
        .map(taught -> readWord(taught, frameDraw, wordHelp))
        .toList();
  }

  private Stage findStage(StoredLearner learner) {
    Set<String> heldWordIds =
        learner.cards().stream().map(HeldCard::wordId).collect(Collectors.toUnmodifiableSet());
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    return Stage.of(lessonCatalog.lessons(), heldWordIds, placedOutBands, bandCatalog);
  }

  private List<HeldCard> findReadableCards(LearnerSnapshot snapshot) {
    Instant earliestDueAt = snapshot.readAt().plusSeconds(terms.secondsBeforeDue());
    List<HeldCard> readable =
        snapshot.learner().cards().stream()
            .filter(held -> !(held.card() instanceof EnteredCard))
            .filter(held -> !cardSchedule.dueInstantOf(held.card()).isBefore(earliestDueAt))
            .toList();
    return DayOrder.at(snapshot.readAt()).sort(readable);
  }

  private Optional<TaughtCard> findTaughtCard(HeldCard held) {
    return lessonCatalog.lessonOfWord(held.wordId()).stream()
        .flatMap(lesson -> lesson.words().stream())
        .filter(word -> word.id().equals(held.wordId()))
        .findFirst()
        .map(word -> new TaughtCard(word, held.card()));
  }

  private static KeepGoingWord readWord(TaughtCard taught, FrameDraw frameDraw, WordHelp wordHelp) {
    LessonWord word = taught.word();
    Withholding unitItself = (wordId, _) -> word.isUnit() && wordId.equals(word.id());
    List<List<FrameSpan>> frames =
        frameDraw.chooseFramesToRead(word, taught.card()).stream()
            .map(frame -> wordHelp.readFrame(word, frame, unitItself))
            .toList();
    return new KeepGoingWord(word.id(), frames);
  }

  private record TaughtCard(LessonWord word, MemoryCard card) {}
}
