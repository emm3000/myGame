package com.emm.mygame.backend.learning.reviews.application.requestreviewhint;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.HintOnRecognitionException;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.SentenceAwaitingGradeException;
import java.time.Clock;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RequestReviewHint {

  private final PlayerRepository players;
  private final DueReviewAdmission admission;
  private final PendingReviewRepository pendingReviews;
  private final Clock clock;

  public RequestReviewHint(
      PlayerRepository players,
      DueReviewAdmission admission,
      PendingReviewRepository pendingReviews,
      Clock clock) {
    this.players = players;
    this.admission = admission;
    this.pendingReviews = pendingReviews;
    this.clock = clock;
  }

  @Transactional
  public ReviewHint execute(RequestReviewHintCommand command) {
    players.lock(command.playerId());
    DueReview review = admission.admit(command.playerId(), command.wordId(), clock.instant());
    if (ReviewFormat.of(review.held().card()) == ReviewFormat.RECOGNITION) {
      throw new HintOnRecognitionException();
    }
    PendingReview pending =
        pendingReviews.find(command.playerId(), command.wordId()).orElseGet(PendingReview::fresh);
    if (pending.typedSentence().isPresent()) {
      throw new SentenceAwaitingGradeException();
    }
    pendingReviews.saveAll(command.playerId(), Map.of(command.wordId(), hinted(pending)));
    return ReviewHint.of(review.taught().word().acceptedForms().getFirst());
  }

  private static PendingReview hinted(PendingReview pending) {
    return new PendingReview(
        true, pending.shownFrame().orElse(null), pending.nearMissAnswer().orElse(null), null);
  }
}
