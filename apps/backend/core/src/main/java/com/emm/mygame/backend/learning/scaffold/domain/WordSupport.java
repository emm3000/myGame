package com.emm.mygame.backend.learning.scaffold.domain;

import java.util.Locale;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

public record WordSupport(SupportPlace shown, String text, SupportLanguage language) {

  private static final Pattern ASCII_WORD = Pattern.compile("[a-z]+");

  public boolean holdsAnyOf(Set<String> lowerCaseWords) {
    return ASCII_WORD
        .matcher(text.toLowerCase(Locale.ROOT))
        .results()
        .map(MatchResult::group)
        .anyMatch(lowerCaseWords::contains);
  }
}
