package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record RatedAnswer(String word, String meaning, RatedReview rated)
    implements AnsweredReview {

  public static RatedAnswer of(LessonWord word, Scaffold scaffold, RatedReview rated) {
    return new RatedAnswer(word.acceptedForms().getFirst(), word.meaningUnder(scaffold), rated);
  }
}
