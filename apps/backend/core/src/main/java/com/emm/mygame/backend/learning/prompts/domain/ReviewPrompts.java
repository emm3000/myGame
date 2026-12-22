package com.emm.mygame.backend.learning.prompts.domain;

import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.WordHelp;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.RecognitionChoices;
import com.emm.mygame.backend.learning.reviews.domain.TaughtWord;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ReviewPrompts {

  private final StoredLearner learner;
  private final FrameCatalog frameCatalog;
  private final WordHelp wordHelp;

  public ReviewPrompts(
      StoredLearner learner,
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog) {
    this.learner = learner;
    this.frameCatalog = frameCatalog;
    this.wordHelp = new WordHelp(learner, lessonCatalog, bandCatalog, frameCatalog);
  }

  public ReviewPrompt buildPrompt(DueReview review, PendingReview pending) {
    TaughtWord taught = review.taught();
    LessonWord word = taught.word();
    MemoryCard card = review.held().card();
    String shownFrame = pending.shownFrame().orElseThrow();
    return switch (ReviewFormat.of(card)) {
      case RECOGNITION -> buildRecognition(taught, card, shownFrame);
      case RECALL -> new RecallPrompt(meaningOf(word), readGappedFrame(word, shownFrame));
      case SENTENCE -> buildSentence(word, shownFrame, pending);
    };
  }

  private RecognitionPrompt buildRecognition(
      TaughtWord taught, MemoryCard card, String shownFrame) {
    LessonWord word = taught.word();
    List<OfferedMeaning> choices = offerMeanings(taught, card);
    return new RecognitionPrompt(
        word.acceptedForms().getFirst(),
        wordHelp.readFrame(
            word,
            shownFrame,
            (wordId, support) ->
                wordId.equals(word.id())
                    || choices.stream().anyMatch(choice -> choice.isToldBy(support))),
        choices);
  }

  private List<OfferedMeaning> offerMeanings(TaughtWord taught, MemoryCard card) {
    return new RecognitionChoices(taught.lesson(), learner.heldWordIds())
        .offerChoices(taught.word(), card).stream()
            .map(choice -> new OfferedMeaning(choice.choiceId(), meaningOf(choice.word())))
            .toList();
  }

  private SentencePrompt buildSentence(LessonWord word, String shownFrame, PendingReview pending) {
    Optional<WordComparison> comparison =
        word.findWholeFrame(shownFrame)
            .flatMap(frame ->
                pending.typedSentence().map(typed -> WordComparison.of(word, frame, typed)));
    return new SentencePrompt(
        meaningOf(word), readGappedFrame(word, shownFrame), comparison.orElse(null));
  }

  private List<FrameSpan> readGappedFrame(LessonWord word, String shownFrame) {
    Set<String> answerForms = frameCatalog.findAnswerForms(word.id());
    return wordHelp.readFrame(
        word,
        shownFrame,
        (wordId, support) -> wordId.equals(word.id()) || support.holdsAnyOf(answerForms));
  }

  private String meaningOf(LessonWord word) {
    return word.meaningUnder(learner.scaffold());
  }
}
