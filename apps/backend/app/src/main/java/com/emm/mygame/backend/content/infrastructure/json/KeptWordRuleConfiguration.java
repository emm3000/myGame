package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class KeptWordRuleConfiguration {

  @Bean
  KeptWordRule keptWordRule(LessonFiles files) {
    return new KeptWordRule(MemoryTerms.DEFAULT, files.curriculum().keptSecondsBeforeDue());
  }
}
