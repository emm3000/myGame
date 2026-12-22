package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import java.util.regex.Pattern;

record ServiceRefusal(String failure) {

  private static final Pattern FAILURE_NAME = Pattern.compile("[A-Za-z]{1,64}");

  ServiceRefusal {
    if (failure == null || !FAILURE_NAME.matcher(failure).matches()) {
      throw new IllegalArgumentException("a refusal names its failure in 1 to 64 letters");
    }
  }
}
