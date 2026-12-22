package com.emm.mygame.backend.learning.scaffold.domain;

public enum Scaffold {
  ES,
  NONE;

  public String chooseMeaning(String gloss, String definition) {
    return switch (this) {
      case ES -> gloss;
      case NONE -> definition;
    };
  }

  SupportLanguage meaningLanguage() {
    return switch (this) {
      case ES -> SupportLanguage.ES;
      case NONE -> SupportLanguage.EN;
    };
  }
}
