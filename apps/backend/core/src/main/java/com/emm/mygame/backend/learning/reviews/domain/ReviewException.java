package com.emm.mygame.backend.learning.reviews.domain;

public abstract sealed class ReviewException extends RuntimeException
    permits FrameNotShownException,
        HintOnRecognitionException,
        NoSentenceToGradeException,
        ReviewNotDueException,
        SentenceAwaitingGradeException,
        UnknownChoiceException,
        UnknownWordException,
        WordNotHeldException {}
