package com.emm.mygame.backend.learning.overview.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.frames.infrastructure.http.FrameSpanResponse;
import com.emm.mygame.backend.learning.frames.infrastructure.http.WordSupportResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

class LearnerOverviewResponseTest {

  private static final String READ_AT = "2026-12-20T09:00:00.000Z";

  @Test
  void never_prints_a_word_a_meaning_a_frame_or_a_title() {
    var cena = new WordSupportResponse("beside", "cena", "es");
    var reading =
        new WordReadingResponse(
            "dinner", List.of(new FrameSpanResponse("Come home for ", null, false)));
    var dinner = new LessonWordResponse("word-38", "dinner", "learning", reading, cena);
    var lesson =
        new LearnerLessonResponse(
            "lesson-3", "At the table", "dayToDay", true, false, List.of(dinner), 1);
    var text = new TextTitleResponse("text-1", "Evening", "lesson-3");
    var overview =
        new LearnerOverviewResponse(
            List.of(lesson),
            List.of(text),
            List.of(new BandLineResponse(1, 1, 500)),
            new LearningResponse(new RetainedWordsResponse(0, 1)),
            0,
            0,
            new LessonToStudyStepResponse("lessonToStudy", "lesson-3", text),
            "supported",
            "es",
            1,
            null,
            READ_AT);

    assertThat(overview)
        .asString()
        .doesNotContain(
            "word-", "dinner", "cena", "Come home", "lesson-3", "At the table", "text-1", "Evening")
        .contains(READ_AT);
  }
}
