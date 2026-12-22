package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.answers.domain.TypedAnswerRule;
import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.reviews.domain.AnswerGrade;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewRating;
import com.emm.mygame.backend.learning.reviews.domain.FrameNotShownException;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.learning.reviews.domain.SentenceAwaitingGradeException;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmitReviewAnswer {

  private final PlayerRepository players;
  private final DueReviewAdmission admission;
  private final TypedAnswerRule typedAnswers;
  private final PendingReviewRepository pendingReviews;
  private final DueReviewRating rating;
  private final Clock clock;

  public SubmitReviewAnswer(
      PlayerRepository players,
      DueReviewAdmission admission,
      TypedAnswerRule typedAnswers,
      PendingReviewRepository pendingReviews,
      DueReviewRating rating,
      Clock clock) {
    this.players = players;
    this.admission = admission;
    this.typedAnswers = typedAnswers;
    this.pendingReviews = pendingReviews;
    this.rating = rating;
    this.clock = clock;
  }

  @Transactional
  public AnsweredReview execute(SubmitReviewAnswerCommand command) {
    players.lock(command.playerId());
    Instant now = clock.instant();
    DueReview review = admission.admit(command.playerId(), command.wordId(), now);
    return switch (ReviewFormat.of(review.held().card())) {
      case RECOGNITION -> rate(command, review, review.gradeChoice(command.answer()), now);
      case RECALL -> answerTypedWord(command, review, now);
      case SENTENCE -> answerSentence(command, review, now);
    };
  }

  private AnsweredReview answerTypedWord(
      SubmitReviewAnswerCommand command, DueReview review, Instant now) {
    List<String> acceptedForms = review.taught().word().acceptedForms();
    return switch (typedAnswers.grade(command.answer(), acceptedForms)) {
      case CORRECT -> rate(command, review, AnswerGrade.CORRECT, now);
      case WRONG -> rate(command, review, AnswerGrade.WRONG, now);
      case NEAR_MISS -> answerNearMiss(command, review, now);
    };
  }

  private AnsweredReview answerNearMiss(
      SubmitReviewAnswerCommand command, DueReview review, Instant now) {
    PendingReview pending = findPending(command);
    if (pending.nearMissAnswer().isPresent()) {
      return rate(command, review, AnswerGrade.WRONG, now);
    }
    PendingReview missed = pending.withNearMiss(command.answer());
    pendingReviews.saveAll(command.playerId(), Map.of(command.wordId(), missed));
    return new NearMissAnswer();
  }

  private AnsweredReview answerSentence(
      SubmitReviewAnswerCommand command, DueReview review, Instant now) {
    PendingReview pending = findPending(command);
    if (pending.typedSentence().isPresent()) {
      throw new SentenceAwaitingGradeException();
    }
    LessonWord word = review.taught().word();
    String frame =
        pending.shownFrame().flatMap(word::findWholeFrame).orElseThrow(FrameNotShownException::new);
    WordComparison comparison = WordComparison.of(word, frame, command.answer());
    if (comparison.sentence().isSameSentence()) {
      return new SameSentenceAnswer(frame, rate(command, review, AnswerGrade.CORRECT, now));
    }
    PendingReview typed = pending.withTypedSentence(command.answer());
    pendingReviews.saveAll(command.playerId(), Map.of(command.wordId(), typed));
    return new ComparedAnswer(comparison);
  }

  private PendingReview findPending(SubmitReviewAnswerCommand command) {
    return pendingReviews
        .find(command.playerId(), command.wordId())
        .orElseGet(PendingReview::fresh);
  }

  private RatedAnswer rate(
      SubmitReviewAnswerCommand command, DueReview review, AnswerGrade grade, Instant now) {
    PlayerId playerId = command.playerId();
    RatedReview rated = rating.rate(playerId, review, command.answer(), grade, now);
    LessonWord word = review.taught().word();
    Scaffold scaffold = players.find(playerId).map(Player::scaffold).orElseThrow();
    return new RatedAnswer(word.acceptedForms().getFirst(), word.meaningUnder(scaffold), rated);
  }
}
