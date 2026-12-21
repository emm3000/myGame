package com.emm.mygame.backend.learning.scaffold.domain;

public enum Scaffold {
  ES,
  NONE;

  public String meaningOf(String gloss, String definition) {
    return switch (this) {
      case ES -> gloss;
      case NONE -> definition;
    };
  }
}
