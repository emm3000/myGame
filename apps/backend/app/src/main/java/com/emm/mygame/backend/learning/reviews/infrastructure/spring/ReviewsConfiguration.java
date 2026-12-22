package com.emm.mygame.backend.learning.reviews.infrastructure.spring;

import com.emm.mygame.backend.learning.answers.domain.TypedAnswerRule;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepository;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewRating;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import com.emm.mygame.backend.learning.reviews.domain.ReviewLog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReviewsConfiguration {

  @Bean
  ReviewCalendar reviewCalendar() {
    return new ReviewCalendar(MemoryTerms.DEFAULT);
  }

  @Bean
  DueReviewAdmission dueReviewAdmission(LessonCatalog lessons, CardRepository cards) {
    return new DueReviewAdmission(lessons, cards, MemoryTerms.DEFAULT);
  }

  @Bean
  TypedAnswerRule typedAnswerRule(LessonCatalog lessons) {
    return new TypedAnswerRule(lessons);
  }

  @Bean
  DueReviewRating dueReviewRating(
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      ReviewLog reviewLog,
      RetainedLessonRepository retainedLessons) {
    return new DueReviewRating(
        cards, pendingReviews, reviewLog, retainedLessons, MemoryTerms.DEFAULT);
  }
}
