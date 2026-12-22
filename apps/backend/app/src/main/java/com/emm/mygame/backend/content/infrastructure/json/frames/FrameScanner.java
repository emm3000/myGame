package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class FrameScanner {

  private static final Pattern FORM = Pattern.compile("[A-Za-z]+");

  private FrameScanner() {}

  static List<FrameToken> tokensOf(String text, WordLinker linker) {
    List<FrameToken> tokens = new ArrayList<>();
    int plainFrom = 0;
    Matcher forms = FORM.matcher(text);
    while (forms.find()) {
      Optional<String> wordId = linker.wordIdOf(forms.group(), forms.start());
      if (wordId.isPresent()) {
        addPlainText(tokens, text.substring(plainFrom, forms.start()));
        tokens.add(new LinkedText(forms.group(), wordId.orElseThrow()));
        plainFrom = forms.end();
      }
    }
    addPlainText(tokens, text.substring(plainFrom));
    return List.copyOf(tokens);
  }

  private static void addPlainText(List<FrameToken> tokens, String text) {
    if (!text.isEmpty()) {
      tokens.add(new PlainText(text));
    }
  }
}
