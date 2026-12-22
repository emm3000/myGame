package com.emm.mygame.backend.learning.prompts.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.prompts.domain.DueReviewShowing;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PromptsConfiguration {

  @Bean
  DueReviewShowing dueReviewShowing(
      LessonCatalog lessons,
      BandCatalog bands,
      FrameCatalog frames,
      PendingReviewRepository pendingReviews) {
    return new DueReviewShowing(lessons, bands, frames, pendingReviews);
  }
}
