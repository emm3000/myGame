package com.emm.mygame.backend.content.infrastructure.json.frames;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.FrameSupport;
import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ShippedFramesTest extends SharedPostgres {

  private final LessonCatalog lessonCatalog;
  private final FrameCatalog frameCatalog;

  ShippedFramesTest(LessonCatalog lessonCatalog, FrameCatalog frameCatalog) {
    this.lessonCatalog = lessonCatalog;
    this.frameCatalog = frameCatalog;
  }

  @Test
  void the_tokens_of_every_shipped_frame_join_into_the_frame() {
    assertThat(shippedWords())
        .isNotEmpty()
        .allSatisfy(word ->
            assertThat(framesOf(word))
                .flatExtracting(frame -> List.of(frame.frame(), frame.gappedFrame()))
                .allSatisfy(text ->
                    assertThat(frameCatalog.findTokensOrWholeFrame(word.id(), text))
                        .extracting(FrameToken::text)
                        .satisfies(texts -> assertThat(String.join("", texts)).isEqualTo(text))));
  }

  @Test
  void every_shipped_frame_links_to_its_word_what_its_gapped_frame_blanks() {
    assertThat(shippedWords())
        .isNotEmpty()
        .allSatisfy(word ->
            assertThat(framesOf(word))
                .allSatisfy(frame ->
                    assertThat(blanked(word, frame.frame())).isEqualTo(frame.gappedFrame())));
  }

  @Test
  void the_spans_of_every_shipped_frame_join_into_the_frame() {
    var frameSupport =
        new FrameSupport(lessonCatalog, new WordSupportRule(List.of(), _ -> false, Scaffold.ES));

    assertThat(shippedWords())
        .isNotEmpty()
        .allSatisfy(word ->
            assertThat(framesOf(word))
                .flatExtracting(frame -> List.of(frame.frame(), frame.gappedFrame()))
                .allSatisfy(
                    text -> assertThat(joinedSpans(frameSupport, word, text)).isEqualTo(text)));
  }

  private String joinedSpans(FrameSupport frameSupport, LessonWord word, String text) {
    List<FrameToken> tokens = frameCatalog.findTokensOrWholeFrame(word.id(), text);
    return frameSupport.buildSpans(tokens, (wordId, _) -> wordId.equals(word.id())).stream()
        .map(FrameSpan::text)
        .collect(Collectors.joining());
  }

  private List<LessonWord> shippedWords() {
    return lessonCatalog.lessons().stream().flatMap(lesson -> lesson.words().stream()).toList();
  }

  private String blanked(LessonWord word, String frame) {
    return frameCatalog.findTokensOrWholeFrame(word.id(), frame).stream()
        .map(token ->
            token instanceof LinkedText(_, String wordId) && wordId.equals(word.id())
                ? "____"
                : token.text())
        .collect(Collectors.joining());
  }

  private static List<WordFrame> framesOf(LessonWord word) {
    return Stream.concat(
            Stream.of(word.anchorFrame()), word.laterFrames().stream().map(LaterFrame::wordFrame))
        .toList();
  }
}
