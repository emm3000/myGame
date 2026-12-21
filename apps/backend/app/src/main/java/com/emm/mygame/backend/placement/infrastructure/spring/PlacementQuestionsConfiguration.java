package com.emm.mygame.backend.placement.infrastructure.spring;

import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PlacementQuestionsConfiguration {

  @Bean
  PlacementQuestions placementQuestions(PlacementWordCatalog words) {
    return new PlacementQuestions(words);
  }
}
