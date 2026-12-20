package com.emm.mygame.backend.account.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public record TokenDigest(String value) {

  public static TokenDigest of(String token) {
    byte[] digest = sha256().digest(token.getBytes(StandardCharsets.UTF_8));
    return new TokenDigest(HexFormat.of().formatHex(digest));
  }

  private static MessageDigest sha256() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException missing) {
      throw new IllegalStateException(missing);
    }
  }
}
