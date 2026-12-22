package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.memory.domain.CardReview;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.retention.domain.NewlyRetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepository;
import com.emm.mygame.backend.learning.retention.domain.WordRetention;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class DueReviewRating {

  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final ReviewLog reviewLog;
  private final RetainedLessonRepository retainedLessons;
  private final MemoryTerms terms;

  public DueReviewRating(
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      ReviewLog reviewLog,
      RetainedLessonRepository retainedLessons,
      MemoryTerms terms) {
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.reviewLog = reviewLog;
    this.retainedLessons = retainedLessons;
    this.terms = terms;
  }

  public RatedReview rate(
      PlayerId playerId, DueReview review, String answer, ReviewGrade grade, Instant now) {
    String wordId = review.held().wordId();
    MemoryCard before = review.held().card();
    Optional<PendingReview> waiting = pendingReviews.find(playerId, wordId);
    PendingReview pending = waiting.orElseGet(PendingReview::fresh);
    MemoryRating rating = ratingOf(grade, pending, ReviewFormat.of(before));
    MemoryCard after = new CardReview(terms).reviewed(before, rating, now);
    LoggedAnswer logged = loggedAnswerOf(answer, grade, pending);
    store(
        new ReviewLogEntry(playerId, wordId, now, logged, rating, before, after),
        waiting.isPresent());

    List<HeldCard> learnerCards = review.learnerCardsWith(after);
    var retention = new WordRetention(learnerCards);
    Optional<NewlyRetainedLesson> retainedLesson =
        retain(playerId, review.taught().lesson(), learnerCards, now);
    return new RatedReview(
        rating,
        after,
        new CardSchedule(terms).computeDueInstant(after),
        retention.stableWordCount(),
        retention.retainedWordCount(),
        retainedLesson.orElse(null));
  }

  private void store(ReviewLogEntry entry, boolean isPending) {
    cards.saveAll(entry.playerId(), List.of(new HeldCard(entry.wordId(), entry.after())));
    if (isPending) {
      pendingReviews.delete(entry.playerId(), entry.wordId());
    }
    reviewLog.append(entry);
  }

  private Optional<NewlyRetainedLesson> retain(
      PlayerId playerId, Lesson lesson, List<HeldCard> learnerCards, Instant now) {
    List<String> wordIds = lesson.words().stream().map(LessonWord::id).toList();
    if (!new WordRetention(learnerCards).isLessonRetained(wordIds)) {
      return Optional.empty();
    }
    boolean isAlreadyRetained =
        retainedLessons.findRetainedLessons(playerId).stream()
            .anyMatch(retained -> retained.lessonId().equals(lesson.id()));
    if (isAlreadyRetained) {
      return Optional.empty();
    }
    retainedLessons.addIfAbsent(playerId, new RetainedLesson(lesson.id(), now));
    return Optional.of(NewlyRetainedLesson.of(lesson, learnerCards));
  }

  private static LoggedAnswer loggedAnswerOf(
      String answer, ReviewGrade grade, PendingReview pending) {
    return new LoggedAnswer(
        answer,
        pending.nearMissAnswer().orElse(null),
        pending.isHintShown(),
        pending.shownFrame().orElse(null),
        grade instanceof SentenceGrade sentenceGrade ? sentenceGrade : null);
  }

  private static MemoryRating ratingOf(
      ReviewGrade grade, PendingReview pending, ReviewFormat format) {
    return switch (grade) {
      case AnswerGrade.WRONG, SentenceGrade.MISSED -> MemoryRating.AGAIN;
      case SentenceGrade.CLOSE -> MemoryRating.HARD;
      case AnswerGrade.CORRECT ->
          wasHelped(pending, format) ? MemoryRating.HARD : MemoryRating.GOOD;
    };
  }

  private static boolean wasHelped(PendingReview pending, ReviewFormat format) {
    boolean isSecondTry = format == ReviewFormat.RECALL && pending.nearMissAnswer().isPresent();
    return pending.isHintShown() || isSecondTry;
  }
}
