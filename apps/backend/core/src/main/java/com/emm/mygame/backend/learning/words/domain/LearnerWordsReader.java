package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.Optional;

public interface LearnerWordsReader {

  Optional<StoredLearnerWords> find(PlayerId playerId, int reviewsPerWord);
}
