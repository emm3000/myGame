package com.emm.mygame.backend.learning.feedback.domain;

public abstract sealed class FeedbackException extends RuntimeException
    permits FeedbackBudgetSpentException,
        OwnSentenceRefusedException,
        SentenceFeedbackUnavailableException {}
