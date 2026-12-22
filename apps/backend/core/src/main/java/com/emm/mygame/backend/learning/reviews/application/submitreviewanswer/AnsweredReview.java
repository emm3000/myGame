package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

import com.emm.mygame.backend.learning.reviews.domain.RatedReview;

public record AnsweredReview(String word, String meaning, RatedReview rated) {}
