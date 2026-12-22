package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshot;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshotCommand;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReadLearnerSnapshotController {

  private final ReadLearnerSnapshot readLearnerSnapshot;
  private final LearnerOverviewAnswers answers;

  ReadLearnerSnapshotController(
      ReadLearnerSnapshot readLearnerSnapshot, LearnerOverviewAnswers answers) {
    this.readLearnerSnapshot = readLearnerSnapshot;
    this.answers = answers;
  }

  @GetMapping("/learner")
  LearnerOverviewResponse readLearner(@AuthenticationPrincipal Session session) {
    LearnerSnapshot snapshot =
        readLearnerSnapshot.execute(new ReadLearnerSnapshotCommand(session.playerId()));
    return answers.buildOverview(snapshot);
  }
}
