package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.placement.domain.PlacementAnswers;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

record AnswerPlacementRequest(
    @Min(1) @Max(3) @Digits(integer = 1, fraction = 0) double band,
    @NotNull @Size(min = 1, max = 30) List<@NotNull @Valid PlacementAnswerRequest> answers) {

  AnswerPlacementRequest {
    if (!Double.isFinite(band)) {
      throw new IllegalArgumentException("Band " + band + " is not finite");
    }
  }

  PlacementAnswers toAnswers() {
    return new PlacementAnswers(answers.stream().map(PlacementAnswerRequest::toAnswer).toList());
  }

  @Override
  public String toString() {
    return "AnswerPlacementRequest[band=redacted, answers=redacted]";
  }
}
