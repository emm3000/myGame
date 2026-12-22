package com.emm.mygame.backend.learning.curriculum.application.startlesson;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.LessonAlreadyStudiedException;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.overview.domain.LearnerReader;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StartLesson {

  private final PlayerRepository players;
  private final LearnerReader learners;
  private final CardRepository cards;
  private final BandStartRepository bandStarts;
  private final LessonCatalog lessons;
  private final BandCatalog bands;
  private final Clock clock;

  public StartLesson(
      PlayerRepository players,
      LearnerReader learners,
      CardRepository cards,
      BandStartRepository bandStarts,
      LessonCatalog lessons,
      BandCatalog bands,
      Clock clock) {
    this.players = players;
    this.learners = learners;
    this.cards = cards;
    this.bandStarts = bandStarts;
    this.lessons = lessons;
    this.bands = bands;
    this.clock = clock;
  }

  @Transactional
  public LearnerSnapshot execute(StartLessonCommand command) {
    players.lock(command.playerId());
    Instant now = clock.instant();
    StoredLearner learner = learners.find(command.playerId()).orElseThrow();
    Lesson lesson =
        lessons.findLesson(command.lessonId()).orElseThrow(LessonNotFoundException::new);
    List<LessonWord> entering = lesson.findWordsWithoutCard(learner.heldWordIds());
    if (entering.isEmpty()) {
      throw new LessonAlreadyStudiedException();
    }
    enterCards(command.playerId(), entering, now);
    startBand(command.playerId(), lesson, PlacedOutBands.of(learner.placementScores()), now);
    return new LearnerSnapshot(learners.find(command.playerId()).orElseThrow(), now);
  }

  private void startBand(PlayerId playerId, Lesson lesson, PlacedOutBands placedOut, Instant now) {
    bands
        .findBandOfLesson(lesson.id())
        .filter(band -> !placedOut.bands().contains(band))
        .ifPresent(band -> bandStarts.addIfAbsent(playerId, new BandStart(band, now)));
  }

  private void enterCards(PlayerId playerId, List<LessonWord> words, Instant now) {
    var entered = new EnteredCard(now);
    cards.saveAll(playerId, words.stream().map(word -> new HeldCard(word.id(), entered)).toList());
  }
}
