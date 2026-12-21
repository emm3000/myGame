package com.emm.mygame.backend.placement.domain;

public record PlacementWord(
    String id, String headword, String word, String gloss, String definition, boolean isChrome) {}
