package com.emm.mygame.backend.platform.domain;

import java.time.Instant;
import java.util.HexFormat;

public record TextHash(int bits) implements Comparable<TextHash> {

  public static TextHash of(String text, TextHash seed) {
    TextHash hash = seed;
    for (int codePoint : text.codePoints().toArray()) {
      hash = hash.mixedWith(codePoint);
    }
    return hash;
  }

  public static TextHash of(String text, Instant key) {
    long milliseconds = key.toEpochMilli();
    TextHash lowHalf = new TextHash((int) milliseconds).mixed();
    return of(text, lowHalf.mixedWith((int) (milliseconds >> 32)));
  }

  public TextHash mixed() {
    int first = (bits ^ (bits >>> 16)) * 0x7feb352d;
    int second = (first ^ (first >>> 15)) * 0x846ca68b;
    return new TextHash(second ^ (second >>> 16));
  }

  public TextHash mixedWith(int value) {
    return new TextHash(bits ^ value).mixed();
  }

  public String toHex() {
    return HexFormat.of().toHexDigits(bits);
  }

  @Override
  public int compareTo(TextHash other) {
    return Integer.compareUnsigned(bits, other.bits);
  }
}
