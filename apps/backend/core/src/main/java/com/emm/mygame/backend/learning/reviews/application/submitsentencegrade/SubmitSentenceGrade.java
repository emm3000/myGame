package com.emm.mygame.backend.learning.reviews.application.submitsentencegrade;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewRating;
import com.emm.mygame.backend.learning.reviews.domain.NoSentenceToGradeException;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmitSentenceGrade {

  private final PlayerRepository players;
  private final DueReviewAdmission admission;
  private final PendingReviewRepository pendingReviews;
  private final DueReviewRating rating;
  private final Clock clock;

  public SubmitSentenceGrade(
      PlayerRepository players,
      DueReviewAdmission admission,
      PendingReviewRepository pendingReviews,
      DueReviewRating rating,
      Clock clock) {
    this.players = players;
    this.admission = admission;
    this.pendingReviews = pendingReviews;
    this.rating = rating;
    this.clock = clock;
  }

  @Transactional
  public GradedSentence execute(SubmitSentenceGradeCommand command) {
    PlayerId playerId = command.playerId();
    players.lock(playerId);
    Instant now = clock.instant();
    DueReview review = admission.admit(playerId, command.wordId(), now);
    String sentence =
        pendingReviews
            .find(playerId, command.wordId())
            .flatMap(PendingReview::typedSentence)
            .orElseThrow(NoSentenceToGradeException::new);
    RatedReview rated = rating.rate(playerId, review, sentence, command.grade(), now);
    Scaffold scaffold = players.find(playerId).map(Player::scaffold).orElseThrow();
    return new GradedSentence(
        command.grade(), RatedAnswer.of(review.taught().word(), scaffold, rated));
  }
}
