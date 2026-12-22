package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;

record StudiedWord(LessonWord lessonWord, CardWithReviews card) {

  String wordId() {
    return lessonWord.id();
  }

  HeldCard held() {
    return card.held();
  }
}
