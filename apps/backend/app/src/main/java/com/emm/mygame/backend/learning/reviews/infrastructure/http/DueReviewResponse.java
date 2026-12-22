package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.prompts.domain.PromptedReview;
import com.emm.mygame.backend.learning.prompts.domain.RecallPrompt;
import com.emm.mygame.backend.learning.prompts.domain.RecognitionPrompt;
import com.emm.mygame.backend.learning.prompts.domain.SentencePrompt;

sealed interface DueReviewResponse
    permits RecognitionReviewResponse, RecallReviewResponse, SentenceReviewResponse {

  static DueReviewResponse from(PromptedReview review) {
    return switch (review.prompt()) {
      case RecognitionPrompt recognition -> RecognitionReviewResponse.from(review, recognition);
      case RecallPrompt recall -> RecallReviewResponse.from(review, recall);
      case SentencePrompt sentence -> SentenceReviewResponse.from(review, sentence);
    };
  }
}
