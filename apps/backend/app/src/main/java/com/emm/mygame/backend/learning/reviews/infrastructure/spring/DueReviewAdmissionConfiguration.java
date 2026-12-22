package com.emm.mygame.backend.learning.reviews.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class DueReviewAdmissionConfiguration {

  @Bean
  DueReviewAdmission dueReviewAdmission(LessonCatalog lessons, CardRepository cards) {
    return new DueReviewAdmission(lessons, cards, MemoryTerms.DEFAULT);
  }
}
