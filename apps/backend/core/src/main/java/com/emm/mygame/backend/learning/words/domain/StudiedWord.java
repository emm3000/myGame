package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;

record StudiedWord(LessonWord word, CardWithReviews card) {

  String wordId() {
    return word.id();
  }

  HeldCard held() {
    return card.held();
  }
}
