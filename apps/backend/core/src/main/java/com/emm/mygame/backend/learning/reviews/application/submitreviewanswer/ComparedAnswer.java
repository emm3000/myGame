package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import com.emm.mygame.backend.learning.answers.domain.WordComparison;

public record ComparedAnswer(WordComparison comparison) implements AnsweredReview {}
