package com.emm.mygame.backend.learning.prompts.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameDraw;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.reviews.domain.DueCard;
import com.emm.mygame.backend.learning.reviews.domain.DueCards;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.TaughtWord;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DueReviewShowing {

  private final LessonCatalog lessons;
  private final BandCatalog bands;
  private final FrameCatalog frames;
  private final PendingReviewRepository pendingReviews;

  public DueReviewShowing(
      LessonCatalog lessons,
      BandCatalog bands,
      FrameCatalog frames,
      PendingReviewRepository pendingReviews) {
    this.lessons = lessons;
    this.bands = bands;
    this.frames = frames;
    this.pendingReviews = pendingReviews;
  }

  public List<PromptedReview> show(PlayerId playerId, StoredLearner learner, DueCards dueCards) {
    Map<String, PendingReview> waiting = pendingReviews.findPendingReviews(playerId);
    var frameDraw = new FrameDraw(findStage(learner));
    List<ShownReview> shown =
        dueCards.inDueOrder().stream()
            .map(due -> showFrame(due, learner, waiting, frameDraw))
            .toList();
    keepFirstFrames(playerId, shown);
    var prompts = new ReviewPrompts(learner, lessons, bands, frames);
    return shown.stream().map(review -> review.promptedBy(prompts)).toList();
  }

  private Stage findStage(StoredLearner learner) {
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    return Stage.of(lessons.lessons(), learner.heldWordIds(), placedOutBands, bands);
  }

  private ShownReview showFrame(
      DueCard due, StoredLearner learner, Map<String, PendingReview> waiting, FrameDraw frameDraw) {
    HeldCard held = due.held();
    TaughtWord taught = TaughtWord.of(held.wordId(), lessons);
    var review = new DueReview(taught, held, learner.cards());
    PendingReview pending = waiting.getOrDefault(held.wordId(), PendingReview.fresh());
    if (pending.shownFrame().isPresent()) {
      return new ShownReview(due, review, pending, false);
    }
    String firstFrame = frameDraw.chooseShownFrame(taught.word(), held.card());
    return new ShownReview(due, review, pending.withShownFrame(firstFrame), true);
  }

  private void keepFirstFrames(PlayerId playerId, List<ShownReview> shown) {
    pendingReviews.saveAll(
        playerId,
        shown.stream()
            .filter(ShownReview::isFirstShowing)
            .collect(
                Collectors.toUnmodifiableMap(
                    review -> review.due().held().wordId(), ShownReview::pending)));
  }

  private record ShownReview(
      DueCard due, DueReview review, PendingReview pending, boolean isFirstShowing) {

    private PromptedReview promptedBy(ReviewPrompts prompts) {
      return new PromptedReview(
          due.held().wordId(),
          review.taught().lesson().id(),
          due.dueAt(),
          prompts.buildPrompt(review, pending));
    }
  }
}
