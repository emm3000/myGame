package com.emm.mygame.backend.learning.curriculum.application.startlesson;

import com.emm.mygame.backend.account.domain.PlayerId;

public record StartLessonCommand(PlayerId playerId, String lessonId) {}
