package com.emm.mygame.backend.learning.feedback.domain;

public sealed interface SentenceFeedback
    permits NaturalSentence, CorrectedSentence, UnclearSentence {}
