package com.emm.mygame.backend.learning.reviews.application.requestreviewhint;

import com.emm.mygame.backend.learning.answers.domain.NormalizedAnswer;
import java.util.List;
import java.util.stream.Stream;

public record ReviewHint(List<WordHint> words) {

  public ReviewHint {
    words = List.copyOf(words);
  }

  static ReviewHint of(String form) {
    String[] words = new NormalizedAnswer(form).text().split(" ");
    return new ReviewHint(Stream.of(words).map(WordHint::of).toList());
  }
}
