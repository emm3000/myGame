package com.emm.mygame.backend.platform.domain;

import java.util.HexFormat;

public record TextHash(int bits) implements Comparable<TextHash> {

  public static TextHash of(String text, TextHash seed) {
    TextHash hash = seed;
    for (int codePoint : text.codePoints().toArray()) {
      hash = new TextHash(hash.bits ^ codePoint).mixed();
    }
    return hash;
  }

  public TextHash mixed() {
    int first = (bits ^ (bits >>> 16)) * 0x7feb352d;
    int second = (first ^ (first >>> 15)) * 0x846ca68b;
    return new TextHash(second ^ (second >>> 16));
  }

  public String toHex() {
    return HexFormat.of().toHexDigits(bits);
  }

  @Override
  public int compareTo(TextHash other) {
    return Integer.compareUnsigned(bits, other.bits);
  }
}
