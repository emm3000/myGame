package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.words.domain.WordsToWorkOnTerms;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class WordsToWorkOnConfiguration {

  @Bean
  WordsToWorkOnTerms wordsToWorkOnTerms(LessonFiles files) {
    CurriculumFile.WordsToWorkOn terms = files.curriculum().wordsToWorkOn();
    return new WordsToWorkOnTerms(terms.misses(), terms.lastReviews(), terms.wordsPerRead());
  }
}
