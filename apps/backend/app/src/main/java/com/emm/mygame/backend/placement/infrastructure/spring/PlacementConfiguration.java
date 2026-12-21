package com.emm.mygame.backend.placement.infrastructure.spring;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.placement.domain.PlacementAdmission;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PlacementConfiguration {

  @Bean
  PlacementOffer placementOffer(PlacementWordCatalog words, BandCatalog bands) {
    return new PlacementOffer(words, bands);
  }

  @Bean
  PlacementAdmission placementAdmission(
      PlacementRepository placements, BandStartRepository bandStarts, PlacementOffer offer) {
    return new PlacementAdmission(placements, bandStarts, offer);
  }

  @Bean
  PlacementViews placementViews(
      PlayerRepository players, BandStartRepository bandStarts, PlacementQuestions questions) {
    return new PlacementViews(players, bandStarts, questions);
  }
}
