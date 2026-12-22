package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudget;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class FeedbackBudgetConfiguration {

  @Bean
  FeedbackBudget feedbackBudget(LessonFiles files) {
    CurriculumFile.FeedbackBudget terms = files.curriculum().feedbackBudget();
    return new FeedbackBudget(terms.requestsPerPlayer(), terms.requestsPerGame());
  }
}
