package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.frames.infrastructure.http.TextSpanResponse;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ServeDueReviewsResponseTest {

  private static final String DUE_AT = "2026-12-20T09:00:00.000Z";
  private static final List<TextSpanResponse> FRAME =
      List.of(new TextSpanResponse("Eat your food.", null));

  @ParameterizedTest
  @MethodSource("reviewsOfEachMode")
  void never_prints_a_word_a_lesson_a_frame_a_meaning_or_what_was_typed(DueReviewResponse review) {
    var response = new ServeDueReviewsResponse(List.of(review), List.of("lesson-3"), null, DUE_AT);

    assertThat(response)
        .asString()
        .doesNotContain("word-38", "lesson-3", "food", "comida", "Eat", "now");
  }

  private static Stream<DueReviewResponse> reviewsOfEachMode() {
    var comparison =
        new SentenceComparisonResponse(
            "food",
            List.of(new ComparedFrameSpanResponse("Eat", false)),
            List.of(new ComparedTypedSpanResponse("now", true)));
    return Stream.of(
        new RecognitionReviewResponse(
            "word-38",
            "lesson-3",
            DUE_AT,
            "recognition",
            "food",
            FRAME,
            List.of(new OfferedMeaningResponse("5f6c1476", "comida"))),
        new RecallReviewResponse("word-38", "lesson-3", DUE_AT, "recall", "comida", FRAME),
        new SentenceReviewResponse(
            "word-38", "lesson-3", DUE_AT, "sentence", "comida", FRAME, comparison));
  }
}
