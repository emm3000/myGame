package com.emm.mygame.backend.learning.words.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsRule;
import com.emm.mygame.backend.learning.words.domain.WordsToWorkOnTerms;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LearnerWordsConfiguration {

  @Bean
  LearnerWordsRule learnerWordsRule(
      LessonCatalog lessonCatalog,
      FrameCatalog frameCatalog,
      KeptWordRule keptWordRule,
      WordsToWorkOnTerms toWorkOnTerms) {
    return new LearnerWordsRule(lessonCatalog, frameCatalog, keptWordRule, toWorkOnTerms);
  }
}
