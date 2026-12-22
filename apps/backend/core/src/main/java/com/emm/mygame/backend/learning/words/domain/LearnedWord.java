package com.emm.mygame.backend.learning.words.domain;

import java.time.Instant;
import java.util.Comparator;

record LearnedWord(String wordId, Instant provedAt) {

  static final Comparator<LearnedWord> LATEST_PROOF_FIRST =
      Comparator.comparing(LearnedWord::provedAt, Comparator.reverseOrder())
          .thenComparing(LearnedWord::wordId);
}
