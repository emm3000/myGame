package com.emm.mygame.backend.learning.prompts.domain;

import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;

public record OfferedMeaning(String choiceId, String meaning) {

  boolean isToldBy(WordSupport support) {
    return meaning.equals(support.text());
  }
}
