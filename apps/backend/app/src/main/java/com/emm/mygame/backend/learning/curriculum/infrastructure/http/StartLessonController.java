package com.emm.mygame.backend.learning.curriculum.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.curriculum.application.startlesson.StartLesson;
import com.emm.mygame.backend.learning.curriculum.application.startlesson.StartLessonCommand;
import com.emm.mygame.backend.learning.overview.infrastructure.http.LearnerOverviewAnswers;
import com.emm.mygame.backend.learning.overview.infrastructure.http.LearnerOverviewResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StartLessonController {

  private final StartLesson startLesson;
  private final LearnerOverviewAnswers answers;

  StartLessonController(StartLesson startLesson, LearnerOverviewAnswers answers) {
    this.startLesson = startLesson;
    this.answers = answers;
  }

  @PostMapping("/lessons")
  LearnerOverviewResponse start(
      @AuthenticationPrincipal Session session, @Valid @RequestBody StartLessonRequest request) {
    return answers.buildOverview(
        startLesson.execute(new StartLessonCommand(session.playerId(), request.lessonId())));
  }
}
