package com.emm.mygame.backend.learning.reviews.application.submitsentencegrade;

import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;

public record GradedSentence(SentenceGrade grade, RatedAnswer answer) {}
