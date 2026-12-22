package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import com.emm.mygame.backend.learning.reviews.domain.LoggedAnswer;
import com.emm.mygame.backend.learning.reviews.domain.ReviewLogEntry;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.EmbeddedColumnNaming;

@Entity
@Table(name = "review_log")
class ReviewLogEntryEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private UUID playerId;
  private String wordId;
  private Instant reviewedAt;

  @ColumnTransformer(write = "?::review_format")
  private String format;

  private String answer;
  private String nearMissAnswer;
  private boolean hintShown;

  @ColumnTransformer(write = "?::memory_rating")
  private String rating;

  private Integer elapsedDays;
  private String shownFrame;

  @ColumnTransformer(write = "?::sentence_grade")
  private String sentenceGrade;

  @Embedded
  @EmbeddedColumnNaming("before_%s")
  private LoggedCard before;

  @Embedded
  @EmbeddedColumnNaming("after_%s")
  private LoggedCard after;

  protected ReviewLogEntryEntity() {}

  ReviewLogEntryEntity(ReviewLogEntry entry) {
    playerId = entry.playerId().value();
    wordId = entry.wordId();
    reviewedAt = entry.reviewedAt().truncatedTo(ChronoUnit.MILLIS);
    format = EnumLabel.of(entry.format());
    rating = EnumLabel.of(entry.rating());
    entry.elapsedDays().ifPresent(days -> elapsedDays = Math.toIntExact(days));
    before = new LoggedCard(entry.before());
    after = new LoggedCard(entry.after());
    fillAnswer(entry.answer());
  }

  private void fillAnswer(LoggedAnswer logged) {
    answer = logged.text();
    nearMissAnswer = logged.nearMissAnswer().orElse(null);
    hintShown = logged.isHintShown();
    shownFrame = logged.shownFrame().orElse(null);
    sentenceGrade = logged.sentenceGrade().map(EnumLabel::of).orElse(null);
  }
}
