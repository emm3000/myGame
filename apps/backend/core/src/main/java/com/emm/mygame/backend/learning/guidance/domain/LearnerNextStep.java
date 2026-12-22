package com.emm.mygame.backend.learning.guidance.domain;

public sealed interface LearnerNextStep permits ReviewsDue, LessonToStudy, CaughtUp {}
