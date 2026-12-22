package com.emm.mygame.backend.learning.feedback.infrastructure.persistence;

import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.feedback.domain.UnclearSentence;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sentence_feedback_requests")
class FeedbackRequestEntity {

  @Id private UUID id;
  private UUID playerId;
  private String wordId;
  private String sentence;
  private String reading;
  private Instant askedAt;
  private String kind;
  private String correction;
  private String failure;

  protected FeedbackRequestEntity() {}

  SentenceFeedback feedback() {
    return switch (kind) {
      case "natural" -> new NaturalSentence();
      case "corrected" -> new CorrectedSentence(correction);
      case "unclear" -> new UnclearSentence();
      default -> throw new IllegalStateException("unknown kind of feedback: " + kind);
    };
  }
}
