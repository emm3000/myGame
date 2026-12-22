package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record HeadwordList(Map<String, Band> bands) {

  private static final String HEADER = "Lemma,SFI Rank,SFI,Adjusted Frequency per Million (U)";
  private static final Pattern ROW =
      Pattern.compile("([A-Za-z]+),([1-9]\\d*),\\d+(?:\\.\\d+)?,\\d+(?:\\.\\d+)?");
  private static final int BAND_SIZE = 1000;

  public HeadwordList {
    bands = Collections.unmodifiableMap(new LinkedHashMap<>(bands));
  }

  static HeadwordList parse(String csv) {
    List<String> lines = csv.lines().toList();
    String header = lines.isEmpty() ? "" : lines.getFirst();
    if (!header.equals(HEADER)) {
      throw new IllegalArgumentException("unexpected header " + header);
    }
    Map<String, Band> bands = new LinkedHashMap<>();
    for (String line : lines.subList(1, lines.size())) {
      if (!line.isEmpty()) {
        Matcher row = ROW.matcher(line);
        if (!row.matches()) {
          throw new IllegalArgumentException("malformed row " + line);
        }
        String headword = lowerCased(row.group(1));
        bands.put(headword, bandOfRank(headword, Integer.parseInt(row.group(2))));
      }
    }
    return new HeadwordList(bands);
  }

  public static String lowerCased(String text) {
    return text.toLowerCase(Locale.ROOT);
  }

  Optional<Band> findBand(String lemma) {
    return Optional.ofNullable(bands.get(lowerCased(lemma)));
  }

  HeadwordList without(List<String> lemmas) {
    Map<String, Band> kept = new LinkedHashMap<>(bands);
    lemmas.stream().map(HeadwordList::lowerCased).forEach(kept::remove);
    return new HeadwordList(kept);
  }

  private static Band bandOfRank(String headword, int rank) {
    int position = (rank - 1) / BAND_SIZE;
    if (position >= Band.values().length) {
      throw new IllegalArgumentException(
          "%s ranks %d, past the last band".formatted(headword, rank));
    }
    return Band.values()[position];
  }
}
