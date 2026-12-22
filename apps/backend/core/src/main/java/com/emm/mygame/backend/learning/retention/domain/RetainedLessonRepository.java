package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.List;

public interface RetainedLessonRepository {

  List<RetainedLesson> findRetainedLessons(PlayerId playerId);

  void addIfAbsent(PlayerId playerId, RetainedLesson lesson);
}
