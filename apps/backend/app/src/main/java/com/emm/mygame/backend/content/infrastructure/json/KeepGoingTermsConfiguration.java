package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.frames.domain.KeepGoingTerms;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class KeepGoingTermsConfiguration {

  @Bean
  KeepGoingTerms keepGoingTerms(LessonFiles files) {
    CurriculumFile.KeepGoing terms = files.curriculum().keepGoing();
    return new KeepGoingTerms(terms.wordsPerRead(), terms.secondsBeforeDue());
  }
}
