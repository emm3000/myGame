package com.emm.mygame.backend.learning.feedback.domain;

import com.emm.mygame.backend.learning.answers.domain.SentenceReading;
import java.util.regex.Pattern;

public final class OwnSentence {

  private static final int MAXIMUM_CODE_POINTS = 200;
  private static final Pattern LETTER = Pattern.compile("\\p{L}");
  private static final Pattern LETTER_OF_ANOTHER_SCRIPT = Pattern.compile("[\\p{L}&&\\P{IsLatin}]");

  private final String text;
  private final String reading;

  private OwnSentence(String text, String reading) {
    this.text = text;
    this.reading = reading;
  }

  public static OwnSentence of(String written) {
    SentenceReading reading = SentenceReading.of(written);
    if (reading.tokens().isEmpty()) {
      throw new OwnSentenceRefusedException(OwnSentenceFault.BLANK);
    }
    if (written.codePointCount(0, written.length()) > MAXIMUM_CODE_POINTS) {
      throw new OwnSentenceRefusedException(OwnSentenceFault.TOO_LONG);
    }
    if (!LETTER.matcher(written).find()) {
      throw new OwnSentenceRefusedException(OwnSentenceFault.NO_LETTER);
    }
    if (LETTER_OF_ANOTHER_SCRIPT.matcher(written).find()) {
      throw new OwnSentenceRefusedException(OwnSentenceFault.NOT_LATIN);
    }
    return new OwnSentence(written, String.join(" ", reading.tokens()));
  }

  public String text() {
    return text;
  }

  public String reading() {
    return reading;
  }
}
