package com.emm.mygame.backend.learning.domain;

public abstract sealed class LearningException extends RuntimeException
    permits LessonAlreadyStudiedException, LessonNotFoundException, TextNotFoundException {}
