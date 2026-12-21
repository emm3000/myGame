package com.emm.mygame.backend.placement.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PlacementOfferConfiguration {

  @Bean
  PlacementOffer placementOffer(PlacementWordCatalog words, BandCatalog bands) {
    return new PlacementOffer(words, bands);
  }
}
