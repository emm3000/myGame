package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.Optional;

public interface LearnerReader {

  Optional<StoredLearner> find(PlayerId playerId);
}
