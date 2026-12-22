package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.reviews.domain.AnswerGrade;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewRating;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmitReviewAnswer {

  private final PlayerRepository players;
  private final DueReviewAdmission admission;
  private final DueReviewRating rating;
  private final Clock clock;

  public SubmitReviewAnswer(
      PlayerRepository players, DueReviewAdmission admission, DueReviewRating rating, Clock clock) {
    this.players = players;
    this.admission = admission;
    this.rating = rating;
    this.clock = clock;
  }

  @Transactional
  public AnsweredReview execute(SubmitReviewAnswerCommand command) {
    PlayerId playerId = command.playerId();
    players.lock(playerId);
    Instant now = clock.instant();
    DueReview review = admission.admit(playerId, command.wordId(), now);
    AnswerGrade grade = gradeAnswer(review, command.answer());
    RatedReview rated = rating.rate(playerId, review, command.answer(), grade, now);
    LessonWord word = review.taught().word();
    Scaffold scaffold = players.find(playerId).map(Player::scaffold).orElseThrow();
    return new AnsweredReview(word.acceptedForms().getFirst(), word.meaningUnder(scaffold), rated);
  }

  private static AnswerGrade gradeAnswer(DueReview review, String answer) {
    return switch (ReviewFormat.of(review.held().card())) {
      case RECOGNITION -> review.gradeChoice(answer);
      case RECALL -> throw new UnsupportedOperationException("#3052 grades a typed word");
      case SENTENCE -> throw new UnsupportedOperationException("#3058 grades a typed sentence");
    };
  }
}
