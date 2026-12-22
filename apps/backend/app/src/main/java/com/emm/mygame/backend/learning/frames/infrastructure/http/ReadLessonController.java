package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.frames.domain.LessonReadings;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshot;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshotCommand;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReadLessonController {

  private final ReadLearnerSnapshot readLearnerSnapshot;
  private final LessonReadings lessonReadings;

  ReadLessonController(ReadLearnerSnapshot readLearnerSnapshot, LessonReadings lessonReadings) {
    this.readLearnerSnapshot = readLearnerSnapshot;
    this.lessonReadings = lessonReadings;
  }

  @GetMapping("/lessons/{lessonId}")
  LessonReadingResponse readLesson(
      @PathVariable String lessonId, @AuthenticationPrincipal Session session) {
    LearnerSnapshot snapshot =
        readLearnerSnapshot.execute(new ReadLearnerSnapshotCommand(session.playerId()));
    return LessonReadingResponse.of(lessonReadings.readLesson(lessonId, snapshot));
  }
}
